#!/bin/bash

while true
do
    clear
    echo "================================="
    echo "  Mods Play ./gradlew build"
    echo "================================="
    echo ""
    echo "Good luck bro the debugging :3."
    echo ""
    echo "[R] clean build --info"
    echo "[Z] compileJava --info"
    echo "[X] checkstyle --info"
    echo "[C] spotbugs --info"
    echo "[Q] quit"
    echo ""

    read -n 1 -s -r -p "Select action: " key
    echo ""
    echo ""

    case "$key" in
        [Rr])
            echo "Running: ./gradlew clean build --info"
            echo ""
            ./gradlew clean build --info
            ;;

        [Zz])
            echo "Running: ./gradlew compileJava --info"
            echo ""
            ./gradlew compileJava --info
            ;;

        [Xx])
            echo "Running: ./gradlew checkstyle --info"
            echo ""
            ./gradlew checkstyle --info
            ;;

        [Cc])
            echo "Running: ./gradlew spotbugs --info"
            echo ""
            ./gradlew spotbugs --info
            ;;

        [Qq])
            break
            ;;

        *)
            echo "Unknown option: $key"
            ;;
    esac

    echo ""
    echo "Debugging Done."
    read -n 1 -s -r -p "Press any key to continue..."
done

echo "Bye bro."
