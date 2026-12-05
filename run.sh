#!/bin/sh
# Compile and run (needs JDK 11 or newer).  Example:  ./run.sh --congested
mkdir -p out && javac -encoding UTF-8 -d out src/*.java && java -cp out Main "$@"
