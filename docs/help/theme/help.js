// La recherche, le choix de la langue et l'agrandissement des captures. Sans script, les pages se lisent entieres.
const results = document.getElementById("results");
const searchField = document.getElementById("help-search");
const sections = helpSearch.prepare(helpSections);

function search() {
  const query = searchField.value;
  if (!query.trim()) { results.hidden = true; return; }
  const found = helpSearch.find(sections, query);
  results.replaceChildren(...found.map((section) => {
    const link = document.createElement("a");
    link.href = `${section.page}.html#${section.id}`;
    link.textContent = section.title;
    const chapter = document.createElement("small");
    chapter.textContent = section.chapter;
    const excerpt = document.createElement("span");
    excerpt.textContent = helpSearch.extract(section, query);
    link.append(chapter, excerpt);
    return link;
  }));
  if (!found.length) {
    const nothing = document.createElement("p");
    nothing.textContent = results.dataset.nothing;
    results.append(nothing);
  }
  results.hidden = false;
}

searchField.addEventListener("input", search);
// Revenir dans le champ remontre les resultats de ce qui y est encore ecrit.
searchField.addEventListener("focus", search);
searchField.addEventListener("keydown", (event) => {
  if (event.key === "Enter") results.querySelector("a")?.click();
  if (event.key === "Escape") results.hidden = true;
  if (event.key === "ArrowDown") { event.preventDefault(); results.querySelector("a")?.focus(); }
});
results.addEventListener("keydown", (event) => {
  if (event.key === "Escape") { searchField.focus(); results.hidden = true; }
  if (event.key !== "ArrowDown" && event.key !== "ArrowUp") return;
  event.preventDefault();
  const next = event.key === "ArrowDown" ? event.target.nextElementSibling : event.target.previousElementSibling ?? searchField;
  next?.focus();
});
document.addEventListener("click", (event) => {
  if (!event.target.closest(".search") || event.target.closest("#results a")) results.hidden = true;
});
document.getElementById("language").addEventListener("change", (event) => { location.href = event.target.value + location.hash; });

const viewer = document.getElementById("viewer");
document.querySelectorAll("a.plate").forEach((link) => link.addEventListener("click", (event) => {
  event.preventDefault();
  const image = viewer.querySelector("img");
  image.src = link.href;
  image.alt = link.querySelector("img").alt;
  viewer.showModal();
}));
viewer.addEventListener("click", () => viewer.close());

// Le sommaire : toujours ouvert a cote du texte, replie au-dessus de lui sur un petit ecran.
const narrow = matchMedia("(max-width: 60rem)");
const contents = document.querySelector(".contents details");
const arrange = () => { contents.open = !narrow.matches; };
narrow.addEventListener("change", arrange);
arrange();

// La partie en cours de lecture, signalee dans le sommaire.
const entries = new Map([...document.querySelectorAll('.contents a[href^="#"]')].map((link) => [link.hash.slice(1), link]));
if (entries.size) {
  const parts = [...document.querySelectorAll("main section")];
  const follow = () => {
    const atEnd = innerHeight + scrollY >= document.documentElement.scrollHeight - 4;
    const current = atEnd ? parts.at(-1) : parts.findLast((part) => part.getBoundingClientRect().top < innerHeight * 0.35) ?? parts[0];
    entries.forEach((link, id) => link.toggleAttribute("data-reading", id === current.id));
  };
  addEventListener("scroll", follow, { passive: true });
  follow();
}
