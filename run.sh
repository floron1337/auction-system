#!/usr/bin/env bash
# shellcheck source=find-java.sh
source "$(dirname "$0")/find-java.sh"
"$JAVA" -Dfile.encoding=UTF-8 -cp "out:lib/*" com.auction.Main
