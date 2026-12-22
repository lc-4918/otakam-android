// Des questions telles qu'on les tape, et la section attendue parmi les trois premieres. Lance par test_build.py.
//     node tools/help/test_search.mjs <aide fabriquee>
import { readFileSync } from "node:fs";
import { runInThisContext } from "node:vm";

const folder = process.argv[2];
runInThisContext(readFileSync(new URL("../../docs/help/theme/search.js", import.meta.url), "utf8"));
const questions = {
  fr: {
    "importer": "library#import", "comment importer une trace": "library#import", "imprter un gpx": "library#import",
    "je veux suivre un itinéraire": "planner#follow", "suivre une trace": "outing#follow", "synchronisation": "account#sync",
    "retrouver mes traces sur mon ordinateur": "account#sync", "points interet": "places#poi", "camping": "places#poi", "restaurants": "places#poi",
    "carte hors ligne": "maps#offline", "télécharger une carte": "maps#offline", "enregistrer mon parcours": "outing#record",
    "batterie": "outing#battery", "waypoints": "tracks#waypoints", "couper": "editing#cut", "inverser une trace": "editing#reverse",
    "alerte": "outing#alert", "mot de passe": "account#create", "supprimer mon compte": "account#profile", "dénivelé": "tracks#stats",
    "changer de téléphone": "support#backup", "sauvegarde": "support#backup", "relief": "maps#relief", "premium": "account#premium",
    "essai gratuit": "account#trial", "mode expert": "settings#expert", "tableau de bord": "outing#dashboard", "mesurer une distance": "tracks#measure",
  },
  en: { "how do I import a track": "library#import", "offline maps": "maps#offline", "record": "outing#record", "campsite": "places#poi", "follow a route": "planner#follow", "sync": "account#sync" },
  es: { "cómo importar una traza": "library#import", "mapa sin conexión": "maps#offline", "grabar": "outing#record", "sincronización": "account#sync" },
  de: { "wie importiere ich einen track": "library#import", "offline karte": "maps#offline", "aufzeichnen": "outing#record", "akku": "outing#battery" },
  it: { "come importare una traccia": "library#import", "mappa offline": "maps#offline", "registrare": "outing#record", "sincronizzazione": "account#sync" },
};
let failures = 0;
for (const [language, expected] of Object.entries(questions)) {
  const sections = helpSearch.prepare(runInThisContext(`(() => { ${readFileSync(`${folder}/${language}/search-data.js`, "utf8")} return helpSections; })()`));
  for (const [question, answer] of Object.entries(expected)) {
    const found = helpSearch.find(sections, question).map((section) => `${section.page}#${section.id}`);
    if (!found.slice(0, 3).includes(answer)) { failures++; console.log(`${language} "${question}" : ${answer} attendu, trouve ${found.slice(0, 5).join(", ") || "rien"}`); }
  }
  if (helpSearch.find(sections, "xyzzyqw").length) { failures++; console.log(`${language} : un mot sans rapport trouve quelque chose`); }
}
process.exit(failures ? 1 : 0);
