package app.suixin.mist;
import android.content.SharedPreferences;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Offline English word prediction, association, Chinese translation hint, spell correction, and custom wordbook overlay. */
final class English {
 static final int CUSTOM_FREQ = 248;
 final String[] keys, words, zh;
 final int[] freq, masks, highFreqIdx;
 final int[] letterStart = new int[27];
 final HashMap<Integer, int[]> bigrams = new HashMap<>();
 volatile Wordbook.Index custom = Wordbook.Index.EMPTY;
 private long customVer = -1L;

 static byte[] readAll(InputStream src) throws IOException {
  ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(4096, src.available()));
  byte[] buf = new byte[16384];
  int n;
  while ((n = src.read(buf)) > 0) out.write(buf, 0, n);
  return out.toByteArray();
 }

 static int letterMask(String s) {
  int m = 0;
  for (int i = 0; i < s.length(); i++) {
   int c = s.charAt(i) - 'a';
   if (c >= 0 && c < 26) m |= 1 << c;
  }
  return m;
 }

 English(InputStream src) throws IOException {
  byte[] data = readAll(src);
  if (data.length < 12 || data[0] != 'S' || data[1] != 'X' || data[2] != 'E' || data[3] != 'N') {
   throw new IOException("english dictionary header");
  }
  DataInputStream in = new DataInputStream(new ByteArrayInputStream(data, 4, data.length - 4));
  int wc = in.readInt(), bc = in.readInt();
  if (wc < 0 || wc > 65535 || bc < 0 || bc > 65535) throw new IOException("english dictionary size");
  keys = new String[wc];
  words = new String[wc];
  zh = new String[wc];
  freq = new int[wc];
  masks = new int[wc];
  Arrays.fill(letterStart, wc);
  int[] hfBuf = new int[wc];
  int hfCount = 0;
  byte[] tmp = new byte[256];
  for (int i = 0; i < wc; i++) {
   int kl = in.readUnsignedByte();
   in.readFully(tmp, 0, kl);
   String k = new String(tmp, 0, kl, StandardCharsets.US_ASCII);
   int dl = in.readUnsignedByte();
   String d;
   if (dl == 0) {
    d = k;
   } else {
    in.readFully(tmp, 0, dl);
    d = new String(tmp, 0, dl, StandardCharsets.UTF_8);
   }
   int f = in.readUnsignedByte();
   int zl = in.readUnsignedByte();
   in.readFully(tmp, 0, zl);
   String z = zl == 0 ? "" : new String(tmp, 0, zl, StandardCharsets.UTF_8);
   keys[i] = k;
   words[i] = d;
   zh[i] = z;
   freq[i] = f;
   masks[i] = letterMask(k);
   int c = k.charAt(0) - 'a';
   if (c >= 0 && c < 26 && letterStart[c] == wc) letterStart[c] = i;
   if (f >= 115) hfBuf[hfCount++] = i;
  }
  for (int c = 25; c >= 0; c--) {
   if (letterStart[c] > letterStart[c + 1]) letterStart[c] = letterStart[c + 1];
  }
  Integer[] boxed = new Integer[hfCount];
  for (int i = 0; i < hfCount; i++) boxed[i] = hfBuf[i];
  Arrays.sort(boxed, (a, b) -> Integer.compare(freq[b], freq[a]));
  highFreqIdx = new int[hfCount];
  for (int i = 0; i < hfCount; i++) highFreqIdx[i] = boxed[i];

  for (int i = 0; i < bc; i++) {
   int prev = in.readUnsignedShort();
   int count = in.readUnsignedByte();
   int[] next = new int[count];
   for (int j = 0; j < count; j++) next[j] = in.readUnsignedShort();
   if (prev < wc) bigrams.put(prev, next);
  }
 }

 void syncCustom(SharedPreferences store, SharedPreferences prefs) {
  if (store == null) return;
  long ver = prefs == null ? 0L : prefs.getLong(Wordbook.VER_KEY, 0L);
  if (ver != customVer) {
   custom = Wordbook.load(store);
   customVer = ver;
  }
 }

 void setCustom(Wordbook.Index idx) {
  custom = idx == null ? Wordbook.Index.EMPTY : idx;
 }

 int findExact(String q) {
  int lo = 0, hi = keys.length - 1;
  while (lo <= hi) {
   int mid = (lo + hi) >>> 1;
   int cmp = keys[mid].compareTo(q);
   if (cmp < 0) lo = mid + 1;
   else if (cmp > 0) hi = mid - 1;
   else return mid;
  }
  return -1;
 }

 int lowerBound(String prefix) {
  int lo = 0, hi = keys.length;
  while (lo < hi) {
   int mid = (lo + hi) >>> 1;
   if (keys[mid].compareTo(prefix) < 0) lo = mid + 1;
   else hi = mid;
  }
  return lo;
 }

 private String wordAt(Wordbook.Index cx, int id) {
  return id >= 0 ? words[id] : cx.words[~id];
 }

 private String zhAt(Wordbook.Index cx, int id) {
  if (id >= 0) return zh[id];
  int ci = ~id;
  if (!cx.zh[ci].isEmpty()) return cx.zh[ci];
  int bi = findExact(cx.keys[ci]);
  return bi >= 0 ? zh[bi] : "自定义词";
 }

 private int freqAt(int id) {
  return id >= 0 ? freq[id] : CUSTOM_FREQ;
 }

 String lookupHint(String q) {
  if (q == null || q.isEmpty()) return "";
  String low = Wordbook.normalizeKey(q);
  if (low.isEmpty()) return "";
  Wordbook.Index cx = custom;
  int ci = cx.findExact(low);
  if (ci >= 0) return zhAt(cx, ~ci);
  int bi = findExact(low);
  return bi >= 0 ? zh[bi] : "";
 }

 Engine.Option lookupExactOption(String raw) {
  String low = raw.toLowerCase(Locale.ROOT);
  Wordbook.Index cx = custom;
  int ci = cx.findExact(low);
  if (ci >= 0) return new Engine.Option(cx.words[ci], low, false, raw.length(), zhAt(cx, ~ci));
  int bi = findExact(low);
  if (bi >= 0 && freq[bi] >= 200) return new Engine.Option(words[bi], low, false, raw.length(), zh[bi]);
  return null;
 }

 static String formatCase(String canonical, String raw) {
  if (raw == null || raw.isEmpty()) return canonical;
  boolean allUpper = raw.length() >= 2;
  for (int i = 0; i < raw.length(); i++) {
   char ch = raw.charAt(i);
   if (Character.isLetter(ch) && !Character.isUpperCase(ch)) { allUpper = false; break; }
  }
  if (allUpper) return canonical.toUpperCase(Locale.ROOT);
  if (Character.isUpperCase(raw.charAt(0))) {
   // Preserve mixed-case brands like iPhone / macOS / iPad unless user typed ALL CAPS.
   for (int i = 1; i < canonical.length(); i++) {
    if (Character.isUpperCase(canonical.charAt(i))) return canonical;
   }
   return Character.toUpperCase(canonical.charAt(0)) + canonical.substring(1);
  }
  return canonical;
 }

 static boolean isVowel(char c) {
  return c == 'a' || c == 'e' || c == 'i' || c == 'o' || c == 'u';
 }

 // Weighted Damerau-Levenshtein cost (10 = 1 standard edit), with early cutoff.
 static int editCost(String a, String b, int maxCost, int[] p2, int[] p1, int[] cur) {
  int m = a.length(), n = b.length();
  if (Math.abs(m - n) * 6 > maxCost) return maxCost + 1;
  for (int j = 0; j <= n; j++) p1[j] = j * 10;
  for (int i = 1; i <= m; i++) {
   char ca = a.charAt(i - 1);
   cur[0] = i * 10;
   int rowMin = cur[0];
   for (int j = 1; j <= n; j++) {
    char cb = b.charAt(j - 1);
    int subCost;
    if (ca == cb) subCost = 0;
    else if (Touch.near(ca, cb)) subCost = 7;
    else if (isVowel(ca) && isVowel(cb)) subCost = 8;
    else subCost = 12;
    int delCost = (i > 1 && ca == a.charAt(i - 2)) ? 6 : 10;
    int insCost = (j > 1 && cb == b.charAt(j - 2)) ? 6 : 10;
    int best = Math.min(p1[j - 1] + subCost, Math.min(p1[j] + delCost, cur[j - 1] + insCost));
    if (i > 1 && j > 1 && ca == b.charAt(j - 2) && a.charAt(i - 2) == cb) {
     best = Math.min(best, p2[j - 2] + 6);
    }
    cur[j] = best;
    if (best < rowMin) rowMin = best;
   }
   if (rowMin > maxCost) return maxCost + 1;
   int[] t = p2; p2 = p1; p1 = cur; cur = t;
  }
  return p1[n];
 }

 // Score ordered subsequence match starting with the same first letter (e.g. msg -> message, bcs -> because).
 static int subseqScore(String q, String w, int f) {
  int qn = q.length(), wn = w.length();
  if (qn < 2 || wn <= qn || wn > qn * 4 + 3 || w.charAt(0) != q.charAt(0) || f < 90) return Integer.MIN_VALUE;
  int qi = 1, prev = 0, contiguous = 0, prefix = 1, gap = 0;
  boolean inPrefix = true;
  for (int wi = 1; wi < wn && qi < qn; wi++) {
   if (w.charAt(wi) == q.charAt(qi)) {
    if (wi == prev + 1) {
     contiguous++;
     if (inPrefix) prefix++;
    } else {
     inPrefix = false;
     gap += wi - prev - 1;
    }
    prev = wi;
    qi++;
   }
  }
  if (qi < qn) return Integer.MIN_VALUE;
  return f * 4 + contiguous * 22 + prefix * 18 - (wn - qn) * 7 - gap * 2;
 }

 static final class TopK {
  final int cap;
  final int[] idx, sc;
  int size;
  TopK(int cap) { this.cap = cap; idx = new int[cap]; sc = new int[cap]; }
  void offer(int index, int score) {
   for (int i = 0; i < size; i++) {
    if (idx[i] == index) {
     if (score <= sc[i]) return;
     sc[i] = score;
     while (i > 0 && sc[i] > sc[i - 1]) {
      int ti = idx[i], ts = sc[i]; idx[i] = idx[i - 1]; sc[i] = sc[i - 1]; idx[i - 1] = ti; sc[i - 1] = ts; i--;
     }
     return;
    }
   }
   if (size == cap && score <= sc[size - 1]) return;
   int at = size < cap ? size++ : cap - 1;
   idx[at] = index; sc[at] = score;
   while (at > 0 && sc[at] > sc[at - 1]) {
    int ti = idx[at], ts = sc[at]; idx[at] = idx[at - 1]; sc[at] = sc[at - 1]; idx[at - 1] = ti; sc[at - 1] = ts; at--;
   }
  }
 }

 List<Engine.Option> nextWords(String prevWord, int limit) {
  List<Engine.Option> out = new ArrayList<>();
  if (prevWord == null || prevWord.isEmpty()) return out;
  int pi = findExact(prevWord.toLowerCase(Locale.ROOT));
  if (pi < 0) return out;
  int[] ids = bigrams.get(pi);
  if (ids == null) return out;
  for (int i = 0; i < Math.min(limit, ids.length); i++) {
   int idx = ids[i];
   out.add(new Engine.Option(words[idx], "", false, 0, zh[idx]));
  }
  return out;
 }

 private int bigramBonus(int wordIdx, int[] prevNext) {
  if (prevNext == null || wordIdx < 0) return 0;
  for (int i = 0; i < prevNext.length; i++) {
   if (prevNext[i] == wordIdx) return 140 - i * 8;
  }
  return 0;
 }

 List<Engine.Option> query(String raw, String spatial, boolean correct, String prevWord, int limit) {
  List<Engine.Option> result = new ArrayList<>();
  if (raw == null || raw.isEmpty()) return result;
  Wordbook.Index cx = custom;
  String q = raw.toLowerCase(Locale.ROOT);
  int n = q.length();
  int[] prevNext = null;
  if (prevWord != null && !prevWord.isEmpty()) {
   int pi = findExact(prevWord.toLowerCase(Locale.ROOT));
   if (pi >= 0) prevNext = bigrams.get(pi);
  }

  LinkedHashMap<String, Engine.Option> out = new LinkedHashMap<>();
  int cExact = cx.findExact(q);
  int exact = findExact(q);
  boolean hasExact = cExact >= 0 || exact >= 0;

  // 1. Exact match (custom word overrides built-in display & translation)
  if (cExact >= 0) {
   String text = formatCase(cx.words[cExact], raw);
   out.put(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, false, n, zhAt(cx, ~cExact)));
  } else if (exact >= 0) {
   String text = formatCase(words[exact], raw);
   out.put(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, false, n, zh[exact]));
  }

  // 2. Prefix completion (first letter or first several letters) across built-in + custom wordbook
  int lo = lowerBound(q);
  int hi = lowerBound(q + "{");
  TopK prefixTop = new TopK(Math.max(16, limit));
  for (int i = lo; i < hi; i++) {
   if (i == exact) continue;
   int extra = keys[i].length() - n;
   if (n == 1 && extra == 0) continue;
   int score = freq[i] * 4 - extra * (n == 1 ? 2 : 4) + bigramBonus(i, prevNext);
   prefixTop.offer(i, score);
  }
  if (cx.size() > 0) {
   int clo = cx.lowerBound(q), chi = cx.lowerBound(q + "{");
   for (int i = clo; i < chi; i++) {
    if (i == cExact) continue;
    int extra = cx.keys[i].length() - n;
    int score = CUSTOM_FREQ * 4 + 20 - extra * (n == 1 ? 2 : 4);
    prefixTop.offer(~i, score);
   }
  }

  // For single letter (first-letter prediction), include raw letter right after top words if not already exact
  if (n == 1) {
   int addBeforeRaw = hasExact ? 16 : 3;
   for (int i = 0; i < Math.min(addBeforeRaw, prefixTop.size); i++) {
    int id = prefixTop.idx[i];
    String text = formatCase(wordAt(cx, id), raw);
    out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, false, n, zhAt(cx, id)));
   }
   if (!hasExact) {
    out.putIfAbsent(q, new Engine.Option(raw, q, false, n, "字母"));
   }
   for (int i = addBeforeRaw; i < prefixTop.size && out.size() < limit; i++) {
    int id = prefixTop.idx[i];
    String text = formatCase(wordAt(cx, id), raw);
    out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, false, n, zhAt(cx, id)));
   }
   return new ArrayList<>(out.values());
  }

  // 3. Spatial touch suggestion (when touch model suggests a nearby key)
  TopK fixTop = new TopK(8);
  if (correct && spatial != null && !spatial.isEmpty()) {
   String sq = spatial.toLowerCase(Locale.ROOT);
   if (!sq.equals(q)) {
    int csp = cx.findExact(sq);
    if (csp >= 0 && csp != cExact) {
     fixTop.offer(~csp, CUSTOM_FREQ * 5 + 340);
    }
    int spExact = findExact(sq);
    if (spExact >= 0 && spExact != exact) {
     fixTop.offer(spExact, freq[spExact] * 5 + 320 + bigramBonus(spExact, prevNext));
    } else if (csp < 0) {
     int slo = lowerBound(sq), shi = lowerBound(sq + "{");
     for (int i = slo; i < Math.min(shi, slo + 40); i++) {
      fixTop.offer(i, freq[i] * 4 + 140 - (keys[i].length() - n) * 4);
     }
    }
   }
  }

  // 4. Keyboard-proximity weighted spell correction (full-word + prefix-typo) across built-in + custom
  if (correct && n >= 2 && n <= 32) {
   int maxCost = n == 2 ? 7 : n == 3 ? 12 : n == 4 ? 14 : 18;
   int maxBitDiff = n <= 3 ? 1 : 2;
   int qMask = letterMask(q);
   int[] p2 = new int[36], p1 = new int[36], cur = new int[36];
   for (int i = 0; i < keys.length; i++) {
    if (i == exact) continue;
    String w = keys[i];
    int wn = w.length();
    if (Math.abs(wn - n) > (n >= 5 ? 2 : 1)) continue;
    int wMask = masks[i];
    if (Integer.bitCount(qMask & ~wMask) > maxBitDiff || Integer.bitCount(wMask & ~qMask) > maxBitDiff) continue;
    int cost = editCost(q, w, maxCost, p2, p1, cur);
    if (cost <= maxCost) {
     int sc = freq[i] * 5 - cost * 38 + bigramBonus(i, prevNext);
     if (w.charAt(0) == q.charAt(0)) sc += 30;
     fixTop.offer(i, sc);
    }
   }
   for (int i = 0; i < cx.size(); i++) {
    if (i == cExact) continue;
    String w = cx.keys[i];
    int wn = w.length();
    if (Math.abs(wn - n) > (n >= 5 ? 2 : 1)) continue;
    int wMask = cx.masks[i];
    if (Integer.bitCount(qMask & ~wMask) > maxBitDiff || Integer.bitCount(wMask & ~qMask) > maxBitDiff) continue;
    int cost = editCost(q, w, maxCost, p2, p1, cur);
    if (cost <= maxCost) {
     int sc = CUSTOM_FREQ * 5 + 25 - cost * 38;
     if (w.charAt(0) == q.charAt(0)) sc += 30;
     fixTop.offer(~i, sc);
    }
   }
   // Prefix-typo correction when user is mid-word (e.g. beut -> beautiful, trnas -> translate, keyba -> keyboard)
   if (n >= 4 && !hasExact && prefixTop.size < 3) {
    char c0 = q.charAt(0), c1 = q.charAt(1);
    for (int k = 0; k < highFreqIdx.length; k++) {
     int i = highFreqIdx[k];
     String w = keys[i];
     int wn = w.length();
     if (wn <= n || wn > n + 8) continue;
     char w0 = w.charAt(0);
     if (w0 != c0 && w0 != c1 && !Touch.near(w0, c0)) continue;
     int cost = editCost(q, w.substring(0, n), 10, p2, p1, cur);
     if (cost > 10 && wn > n + 1) {
      cost = Math.min(cost, editCost(q, w.substring(0, n + 1), 10, p2, p1, cur));
     }
     if (cost <= 10) {
      int sc = freq[i] * 4 - cost * 34 - (wn - n) * 5 + bigramBonus(i, prevNext);
      fixTop.offer(i, sc);
     }
    }
    for (int i = 0; i < cx.size(); i++) {
     String w = cx.keys[i];
     int wn = w.length();
     if (wn <= n || wn > n + 10) continue;
     char w0 = w.charAt(0);
     if (w0 != c0 && w0 != c1 && !Touch.near(w0, c0)) continue;
     int cost = editCost(q, w.substring(0, n), 10, p2, p1, cur);
     if (cost > 10 && wn > n + 1) {
      cost = Math.min(cost, editCost(q, w.substring(0, n + 1), 10, p2, p1, cur));
     }
     if (cost <= 10) {
      int sc = CUSTOM_FREQ * 4 + 20 - cost * 34 - (wn - n) * 5;
      fixTop.offer(~i, sc);
     }
    }
   }
  }

  // 5. Subsequence / abbreviation association (same first letter + later letters, e.g. msg -> message, antg -> Antigravity)
  TopK subseqTop = new TopK(8);
  int bucket = q.charAt(0) - 'a';
  if (n >= 2 && bucket >= 0 && bucket < 26) {
   int bStart = letterStart[bucket], bEnd = letterStart[bucket + 1];
   for (int i = bStart; i < bEnd; i++) {
    if (i == exact || keys[i].startsWith(q)) continue;
    int sc = subseqScore(q, keys[i], freq[i]);
    if (sc > Integer.MIN_VALUE) subseqTop.offer(i, sc + bigramBonus(i, prevNext));
   }
   if (cx.size() > 0) {
    String first = q.substring(0, 1);
    int cs = cx.lowerBound(first), ce = cx.lowerBound(first + "{");
    for (int i = cs; i < ce; i++) {
     if (i == cExact || cx.keys[i].startsWith(q)) continue;
     int sc = subseqScore(q, cx.keys[i], CUSTOM_FREQ);
     if (sc > Integer.MIN_VALUE) subseqTop.offer(~i, sc + 20);
    }
   }
  }

  // 6. Suffix / contains association (later letters of a word, e.g. board -> keyboard, gravity -> Antigravity)
  TopK containsTop = new TopK(8);
  if (n >= 3 || (n == 2 && !hasExact && prefixTop.size < 3 && subseqTop.size < 3)) {
   for (int k = 0; k < highFreqIdx.length; k++) {
    int i = highFreqIdx[k];
    if (i == exact) continue;
    String w = keys[i];
    if (w.length() <= n || w.startsWith(q)) continue;
    int pos = w.indexOf(q);
    if (pos <= 0) continue;
    boolean ends = pos + n == w.length();
    int sc = freq[i] * 3 + (ends ? 65 : 0) - (w.length() - n) * 4 + bigramBonus(i, prevNext);
    containsTop.offer(i, sc);
   }
   for (int i = 0; i < cx.size(); i++) {
    if (i == cExact) continue;
    String w = cx.keys[i];
    if (w.length() <= n || w.startsWith(q)) continue;
    int pos = w.indexOf(q);
    if (pos <= 0) continue;
    boolean ends = pos + n == w.length();
    int sc = CUSTOM_FREQ * 3 + 25 + (ends ? 65 : 0) - (w.length() - n) * 4;
    containsTop.offer(~i, sc);
   }
  }

  // Merge candidates cleanly in priority order:
  boolean strongPrefix = prefixTop.size > 0 && (hasExact || freqAt(prefixTop.idx[0]) >= 165);
  boolean strongSubseq = !hasExact && subseqTop.size > 0 && freqAt(subseqTop.idx[0]) >= 220 && subseqTop.sc[0] >= 920;
  boolean strongFix = !hasExact && fixTop.size > 0 && fixTop.sc[0] >= 700;
  boolean fixBeatsSubseq = strongFix && (!strongSubseq || fixTop.sc[0] >= 930);

  if (!hasExact && !strongPrefix) {
   if (fixBeatsSubseq) {
    for (int i = 0; i < Math.min(2, fixTop.size); i++) {
     if (fixTop.sc[i] < 650) break;
     int id = fixTop.idx[i];
     String text = formatCase(wordAt(cx, id), raw);
     out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, true, n, zhAt(cx, id)));
    }
   } else if (strongSubseq) {
    for (int i = 0; i < Math.min(2, subseqTop.size); i++) {
     int id = subseqTop.idx[i];
     String text = formatCase(wordAt(cx, id), raw);
     out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, false, n, zhAt(cx, id)));
    }
   } else if (fixTop.size > 0) {
    int id = fixTop.idx[0];
    String text = formatCase(wordAt(cx, id), raw);
    out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, true, n, zhAt(cx, id)));
   }
   // Always offer literal raw text right next to typo/abbreviation suggestions so user is never trapped
   out.putIfAbsent(q, new Engine.Option(raw, q, false, n, "原文"));
  }

  int prefixCap = hasExact ? Math.min(3, prefixTop.size) : Math.min(5, prefixTop.size);
  for (int i = 0; i < prefixCap && out.size() < limit; i++) {
   int id = prefixTop.idx[i];
   String text = formatCase(wordAt(cx, id), raw);
   out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, false, n, zhAt(cx, id)));
  }

  if (strongFix && strongPrefix) {
   for (int i = 0; i < Math.min(2, fixTop.size) && out.size() < limit; i++) {
    int id = fixTop.idx[i];
    String text = formatCase(wordAt(cx, id), raw);
    out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, true, n, zhAt(cx, id)));
   }
  }

  // Surface high-value later-letter/suffix compound associations (e.g. board -> keyboard, gravity -> Antigravity)
  int containsEarly = containsTop.size > 0 && freqAt(containsTop.idx[0]) >= 200 ? Math.min(3, containsTop.size) : 0;
  for (int i = 0; i < containsEarly && out.size() < limit; i++) {
   int id = containsTop.idx[i];
   String text = formatCase(wordAt(cx, id), raw);
   out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, false, n, zhAt(cx, id)));
  }

  for (int i = 0; i < Math.min(4, subseqTop.size) && out.size() < limit; i++) {
   int id = subseqTop.idx[i];
   String text = formatCase(wordAt(cx, id), raw);
   out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, false, n, zhAt(cx, id)));
  }

  for (int i = prefixCap; i < prefixTop.size && out.size() < limit; i++) {
   int id = prefixTop.idx[i];
   String text = formatCase(wordAt(cx, id), raw);
   out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, false, n, zhAt(cx, id)));
  }

  for (int i = containsEarly; i < containsTop.size && out.size() < limit; i++) {
   int id = containsTop.idx[i];
   String text = formatCase(wordAt(cx, id), raw);
   out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, false, n, zhAt(cx, id)));
  }

  if (!hasExact || (spatial != null && !spatial.equalsIgnoreCase(raw))) {
   for (int i = 0; i < fixTop.size && out.size() < limit; i++) {
    int id = fixTop.idx[i];
    String text = formatCase(wordAt(cx, id), raw);
    out.putIfAbsent(text.toLowerCase(Locale.ROOT), new Engine.Option(text, q, true, n, zhAt(cx, id)));
   }
  }

  if (!hasExact && !out.containsKey(q)) {
   out.put(q, new Engine.Option(raw, q, false, n, "原文"));
  }
  return new ArrayList<>(out.values());
 }

 // Helper for Chinese mode (mixed Chinese/English typing): lookup exact/prefix English words with Chinese hints.
 void augmentChinese(Engine.Choices out, String raw, boolean hasExactChinese, boolean hasAnyChinese, boolean correct) {
  int n = raw.length();
  if (n < 2 || n > 32) return;
  Wordbook.Index cx = custom;
  int cExact = cx.findExact(raw);
  if (cExact >= 0) {
   out.add(new Engine.Option(cx.words[cExact], raw, false, n, zhAt(cx, ~cExact)));
  }
  int exact = findExact(raw);
  if (exact >= 0) {
   boolean okShort = n >= 3 || freq[exact] >= 246 || !words[exact].equals(keys[exact]);
   if (okShort) {
    out.add(new Engine.Option(words[exact], raw, false, n, zh[exact]));
   }
  }
  if (!hasExactChinese && (n >= 4 || !hasAnyChinese)) {
   int lo = lowerBound(raw), hi = lowerBound(raw + "{");
   TopK pref = new TopK(3);
   for (int i = lo; i < hi; i++) {
    if (i == exact) continue;
    int extra = keys[i].length() - n;
    if (extra > 10) continue;
    if (freq[i] >= 160) pref.offer(i, freq[i] * 4 - extra * 5);
   }
   if (cx.size() > 0) {
    int clo = cx.lowerBound(raw), chi = cx.lowerBound(raw + "{");
    for (int i = clo; i < chi; i++) {
     if (i == cExact) continue;
     int extra = cx.keys[i].length() - n;
     if (extra > 12) continue;
     pref.offer(~i, CUSTOM_FREQ * 4 + 20 - extra * 5);
    }
   }
   for (int i = 0; i < pref.size; i++) {
    int id = pref.idx[i];
    out.add(new Engine.Option(wordAt(cx, id), raw, false, n, zhAt(cx, id)));
   }
   if (correct && cExact < 0 && exact < 0 && !hasAnyChinese && pref.size == 0 && n >= 3) {
    List<Engine.Option> fixes = query(raw, raw, true, null, 3);
    for (Engine.Option opt : fixes) {
     if (opt.fix) out.add(opt);
    }
   }
  }
 }
}
