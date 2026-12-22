// Le classement des resultats. On tape une question comme elle vient : les mots vides et inconnus ne genent pas, un mot
// se reconnait au pluriel, conjugue, au milieu d'un mot compose ou avec une faute de frappe.
globalThis.helpSearch = (() => {
  // Les mots de question ne disent rien du sujet cherche. Les autres mots courants pesent deja peu (cf. weigh).
  const EMPTY = new Set(("comment pourquoi quand est ce que qui quoi mon mes ton tes sur avec dans pour pas plus les des une veux peux faire voir "
    + "how what when why where the and with for can want does you your from "
    + "como cuando donde porque quiero puedo hacer para con los las una mis que "
    + "wie was wann warum kann ich will der die das den ein eine einen mein meine mit fur und machen "
    + "come quando dove perche voglio posso fare per con gli una mio mia mie miei che").split(" "));
  const FIELDS = { title: 4, tasks: 3, chapter: 1.5, text: 1 };

  const simplify = (text) => text.normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/ß/g, "ss").toLowerCase();
  const split = (text) => simplify(text).match(/[\p{L}\p{N}]+/gu) ?? [];

  function oneMistake(left, right) {
    if (Math.abs(left.length - right.length) > 1) return false;
    let start = 0;
    while (start < left.length && left[start] === right[start]) start++;
    let end = 0;
    while (end < Math.min(left.length, right.length) - start && left.at(-1 - end) === right.at(-1 - end)) end++;
    const restLeft = left.slice(start, left.length - end), restRight = right.slice(start, right.length - end);
    return (restLeft.length <= 1 && restRight.length <= 1)
      || (restLeft.length === 2 && restLeft === [...restRight].reverse().join(""));
  }

  /** La ressemblance d'un mot tape et d'un mot de l'aide, de 0 a 1. */
  function likeness(asked, word) {
    if (asked === word) return 1;
    if (asked.length < 3) return 0;
    if (word.startsWith(asked)) return 0.85;
    if (asked.length < 4) return 0;
    if (asked.length >= 5 && word.includes(asked)) return 0.7;
    let shared = 0;
    while (shared < asked.length && asked[shared] === word[shared]) shared++;
    if (shared >= Math.max(4, Math.ceil(0.62 * Math.max(asked.length, word.length)))) return 0.7;
    return asked.length >= 5 && word.length >= 4 && oneMistake(asked, word) ? 0.5 : 0;
  }

  function prepare(sections) {
    return sections.map((section) => ({
      ...section, words: Object.fromEntries(Object.keys(FIELDS).map((field) => [field, [...new Set(split(section[field] ?? ""))]])),
    }));
  }

  function find(prepared, query, limit = 8) {
    const typed = [...new Set(split(query))];
    const telling = typed.filter((word) => !EMPTY.has(word) && word.length > 1);
    const asked = telling.length ? telling : typed;
    const scores = prepared.map(() => 0);
    for (const word of asked) {
      const found = prepared.map((section) => {
        let best = 0;
        for (const [field, weight] of Object.entries(FIELDS)) {
          for (const candidate of section.words[field]) best = Math.max(best, weight * likeness(word, candidate));
        }
        return best;
      });
      // Un mot present partout ("trace", "carte") compte moins qu'un mot rare.
      const rarity = Math.log(1 + prepared.length / Math.max(1, found.filter(Boolean).length));
      found.forEach((value, index) => { scores[index] += value * rarity; });
    }
    const best = Math.max(...scores);
    return prepared.map((section, index) => ({ section, score: scores[index] }))
      .filter(({ score }) => score > 0 && score >= best * 0.3)
      .sort((left, right) => right.score - left.score).slice(0, limit).map(({ section }) => section);
  }

  /** Quelques mots autour du premier mot trouve, pour juger du resultat sans ouvrir la page. */
  function extract(section, query) {
    const asked = split(query).filter((word) => !EMPTY.has(word));
    const pieces = [...section.text.matchAll(/[\p{L}\p{N}]+/gu)];
    const hit = pieces.find((piece) => asked.some((word) => likeness(word, simplify(piece[0])) >= 0.7));
    const at = hit?.index ?? 0;
    const start = at < 50 ? 0 : section.text.indexOf(" ", at - 40) + 1;
    const end = start + 110 >= section.text.length ? section.text.length : section.text.lastIndexOf(" ", start + 110);
    return `${start ? "... " : ""}${section.text.slice(start, end)}${end < section.text.length ? " ..." : ""}`;
  }

  return { prepare, find, extract };
})();
