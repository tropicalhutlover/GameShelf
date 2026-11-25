#!/bin/sh
# Replaces data/ with a fresh copy of data_seed/. Safe to run from anywhere.
cd "$(dirname "$0")/.." || exit 1
rm -rf data
cp -r data_seed data
rm -f data/.gitkeep
echo "data/ reset from data_seed/."
