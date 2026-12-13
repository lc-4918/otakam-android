"""
Les lieux de Wikidata que la carte montre, d'apres les classes dont ils descendent. Aucun acces reseau ici.
"""

# Relief, eaux, aires naturelles.
NATURAL_CLASSES = {"Q271669", "Q15324", "Q35145263", "Q8502", "Q133056", "Q35509"}
STRUCTURE = "Q811979"
# Ce qu'on va voir dehors : la nature, les constructions, les sites archeologiques.
WANTED_CLASSES = NATURAL_CLASSES | {STRUCTURE, "Q839954"}

ADMINISTRATIVE = "Q56061"
HOUSE = "Q3947"
FRENCH_COMMUNE = "Q484170"
# Ce dont le point ne designe pas un endroit a voir : localites, cours d'eau, chaines, equipements.
UNWANTED_CLASSES = {
    ADMINISTRATIVE, HOUSE, "Q486972", "Q355304", "Q46831", "Q3914", "Q2385804", "Q16917", "Q55488",
    "Q483110", "Q1656682", "Q34442",
    # Eglises et chapelles (choix de Luc) ; les monasteres restent.
    "Q16970", "Q108325",
    # Monuments aux morts.
    "Q575759",
}
# Les palais et les grands chateaux sont des maisons pour Wikidata : la notoriete les distingue.
FAMOUS_HOUSE_SITELINKS = 10
# Sites majeurs que Wikidata classe aussi comme cours d'eau, stade ou chaine de montagnes.
ALWAYS_KEPT = {
    "Q189764",   # pont du Gard
    "Q623422",   # aqueduc de Roquefavour
    "Q179656",   # arenes de Nimes
    "Q181189",   # arenes d'Arles
    "Q1518970",  # montagne Sainte-Victoire
    "Q581005",   # massif de la Sainte-Baume
    "Q2933615",  # massif des Calanques
    "Q1189890",  # Dentelles de Montmirail
    "Q404745",   # aiguilles de Bavella
    "Q784416",   # aiguilles Rouges
}


def is_wanted(item_id, classes, roots, sitelinks):
    """
    @param classes les classes du lieu
    @param roots celles de WANTED_CLASSES et UNWANTED_CLASSES dont ses classes descendent
    """
    if item_id in ALWAYS_KEPT:
        return True
    if not roots & WANTED_CLASSES:
        return False
    unwanted = roots & UNWANTED_CLASSES
    # Un chateau fort descend aussi des entites administratives, par la chatellenie.
    if STRUCTURE in roots and FRENCH_COMMUNE not in classes:
        unwanted = unwanted - {ADMINISTRATIVE}
    if sitelinks >= FAMOUS_HOUSE_SITELINKS:
        unwanted = unwanted - {HOUSE}
    return not unwanted


def is_natural(roots):
    """Un barrage est aussi une etendue d'eau pour Wikidata : construit l'emporte sur naturel."""
    return bool(roots & NATURAL_CLASSES) and STRUCTURE not in roots
