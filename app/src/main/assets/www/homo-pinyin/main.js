(function () {
  "use strict";

  const charReadings = new Map();
  const readingChars = new Map();
  const pinyinChars = new Map();

  function buildIndex(entries) {
    for (let i = 0; i < entries.length; i++) {
      const e = entries[i];
      const ch = e.char;
      const reading = e.pinyin + e.tone;

      let s = charReadings.get(ch);
      if (!s) {
        s = new Set();
        charReadings.set(ch, s);
      }
      s.add(reading);

      s = readingChars.get(reading);
      if (!s) {
        s = new Set();
        readingChars.set(reading, s);
      }
      s.add(ch);

      s = pinyinChars.get(e.pinyin);
      if (!s) {
        s = new Set();
        pinyinChars.set(e.pinyin, s);
      }
      s.add(ch);
    }
  }

  // ===== 查询 =====
  // 返回 { chars: char[], matchedReadings: Set<"pinyinN">, queryChar: string|null }
  function search(raw) {
    const query = (raw || "").trim().toLowerCase();
    if (!query) return null;

    if (/^[a-z]+[0-9]?$/.test(query)) return searchPinyin(query);
    return searchChar(query);
  }

  function searchPinyin(query) {
    const m = query.match(/^([a-z]+)([0-9])?$/);
    const py = m[1];
    const tone = m[2];

    const matchedReadings = new Set();
    let chars;

    if (tone !== undefined) {
      const r = py + tone;
      matchedReadings.add(r);
      chars = Array.from(readingChars.get(r) || []);
    } else {
      for (let t = 0; t <= 5; t++) matchedReadings.add(py + t);
      chars = Array.from(pinyinChars.get(py) || []);
    }

    return { chars: chars, matchedReadings: matchedReadings, queryChar: null };
  }

  function searchChar(query) {
    const ch = query[0];
    const readings = charReadings.get(ch);
    if (!readings) {
      return { chars: [], matchedReadings: new Set(), queryChar: null };
    }

    const matchedReadings = new Set(readings);
    const charSet = new Set();

    for (const r of readings) {
      const cs = readingChars.get(r);
      if (cs) for (const x of cs) charSet.add(x);
    }
    return {
      chars: Array.from(charSet),
      matchedReadings: matchedReadings,
      queryChar: ch,
    };
  }

  // ===== 格式化 =====
  function formatEntry(ch, matchedReadings) {
    const all = Array.from(charReadings.get(ch));
    const matched = [];
    const other = [];
    for (const r of all) {
      if (matchedReadings.has(r)) matched.push(r);
      else other.push(r);
    }
    matched.sort();
    other.sort();
    return ch + " " + matched.concat(other).join(" ");
  }

  // ===== 渲染 =====
  function render(result, container) {
    container.innerHTML = "";
    if (!result) return;

    if (result.chars.length === 0) {
      const d = document.createElement("div");
      d.className = "empty";
      d.textContent = "没有找到结果";
      container.appendChild(d);
      return;
    }

    // 1) 按读音数量升序；同数量按码点
    result.chars.sort(function (a, b) {
      const ca = charReadings.get(a).size;
      const cb = charReadings.get(b).size;
      if (ca !== cb) return ca - cb;
      return a < b ? -1 : a > b ? 1 : 0;
    });

    // 2) 若是汉字查询，把查询字符提到最顶部
    let ordered = result.chars;
    if (result.queryChar) {
      const idx = ordered.indexOf(result.queryChar);
      if (idx > 0) {
        ordered = [result.queryChar].concat(
          ordered.slice(0, idx),
          ordered.slice(idx + 1),
        );
      }
    }

    const frag = document.createDocumentFragment();
    for (const ch of ordered) {
      const d = document.createElement("div");
      d.className = "result";
      d.textContent = formatEntry(ch, result.matchedReadings);
      frag.appendChild(d);
    }
    container.appendChild(frag);
  }

  // ===== 启动 =====
  if (window.DB && window.DB.entries) {
    buildIndex(window.DB.entries);
  } else {
    console.error("DB 未加载");
  }

  const input = document.getElementById("search");
  const results = document.getElementById("results");

  let timer = null;
  function schedule() {
    clearTimeout(timer);
    timer = setTimeout(function () {
      render(search(input.value), results);
    }, 150);
  }

  input.addEventListener("input", schedule);
})();
