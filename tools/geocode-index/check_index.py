#!/usr/bin/env python3
"""
Verifie un dossier produit par build_index.py avant sa publication, et ecrit ses sommes de controle.

L'application refuse un index dont la taille decompressee n'est pas celle d'index.txt : un ecart publie priverait
le carre de sa recherche hors ligne, sans autre signe. Chaque ligne d'index.txt est donc comparee au fichier.

Usage : check_index.py dossier > SHA256SUMS     (format de sha256sum, relu sur le serveur par publish.sh)
Sort en erreur, sans rien ecrire sur la sortie, au premier dossier incoherent.
"""
import hashlib
import os
import struct
import sys

INDEX_NAME = "index.txt"
TILE_SUFFIX = ".gc.sqlite.gz"


def unpacked_size(path):
    """La taille decompressee annoncee par un fichier gzip : ses quatre derniers octets (modulo 4 Go)."""
    with open(path, "rb") as packed_file:
        packed_file.seek(-4, os.SEEK_END)
        return struct.unpack("<I", packed_file.read(4))[0]


def find_problems(directory):
    """Les incoherences entre index.txt et les fichiers du dossier, une phrase chacune."""
    problems = []
    listed_files = set()
    with open(os.path.join(directory, INDEX_NAME), encoding="utf-8") as index_file:
        lines = [line.split() for line in index_file if line.strip()]
    if not lines:
        problems.append(f"{INDEX_NAME} est vide")
    for fields in lines:
        if len(fields) != 4 or not all(field.isdigit() for field in fields[1:]):
            problems.append(f"ligne illisible : {' '.join(fields)}")
            continue
        file_name = fields[0] + TILE_SUFFIX
        if file_name in listed_files:
            problems.append(f"{file_name} : deux lignes")
        listed_files.add(file_name)
        path = os.path.join(directory, file_name)
        if not os.path.isfile(path):
            problems.append(f"{file_name} : absent")
        elif os.path.getsize(path) != int(fields[1]):
            problems.append(f"{file_name} : {os.path.getsize(path)} octets, {fields[1]} annonces")
        elif os.path.getsize(path) < 4 or unpacked_size(path) != int(fields[2]):
            problems.append(f"{file_name} : la taille decompressee n'est pas {fields[2]}")
    present_files = {name for name in os.listdir(directory) if name.endswith(TILE_SUFFIX)}
    problems += [f"{name} : pas dans {INDEX_NAME}" for name in sorted(present_files - listed_files)]
    return problems


def checksum_lines(directory):
    """Une ligne `somme  nom` par fichier a publier, index.txt compris."""
    names = sorted(name for name in os.listdir(directory) if name.endswith(TILE_SUFFIX)) + [INDEX_NAME]
    lines = []
    for name in names:
        with open(os.path.join(directory, name), "rb") as published_file:
            lines.append(f"{hashlib.file_digest(published_file, 'sha256').hexdigest()}  {name}")
    return lines


def main():
    if len(sys.argv) != 2:
        sys.exit("usage : check_index.py dossier")
    problems = find_problems(sys.argv[1])
    if problems:
        sys.exit("\n".join(problems))
    print("\n".join(checksum_lines(sys.argv[1])))


if __name__ == "__main__":
    main()
