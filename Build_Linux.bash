#!/bin/bash

# =================================
#      AVE Addon Gradle Menu
# =================================

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
CYAN='\033[0;36m'
MAGENTA='\033[0;35m'
BLUE='\033[0;34m'
RESET='\033[0m'
BOLD='\033[1m'


# =================================
# Check Gradle Wrapper
# =================================

if [ ! -f "./gradlew" ]; then
    echo -e "${RED}ERROR:${RESET} ./gradlew tidak ditemukan!"
    echo "Jalankan script ini dari root project."
    exit 1
fi

if [ ! -x "./gradlew" ]; then
    echo -e "${YELLOW}gradlew belum executable.${RESET}"
    echo "Fixing permission..."

    chmod +x ./gradlew

    echo -e "${GREEN}Permission fixed.${RESET}"
    echo
fi


# =================================
# Run Gradle
# =================================

run_gradle() {
    local command="$1"

    clear

    echo -e "${CYAN}${BOLD}=================================${RESET}"
    echo -e "${CYAN}${BOLD}         GRADLE EXECUTOR${RESET}"
    echo -e "${CYAN}${BOLD}=================================${RESET}"
    echo
    echo -e "${YELLOW}Command:${RESET}"
    echo -e "  ./gradlew ${command}"
    echo
    echo -e "${BLUE}Press Ctrl+C to stop Gradle.${RESET}"
    echo

    local start_time
    local end_time
    local duration

    start_time=$(date +%s)

    # Disable user input while Gradle is running.
    # Ctrl+C still works because it is a terminal signal.
    ./gradlew $command < /dev/null

    local exit_code=$?

    end_time=$(date +%s)
    duration=$((end_time - start_time))

    echo

    case "$exit_code" in

        0)
            echo -e "${GREEN}${BOLD}✓ GRADLE SUCCESS${RESET}"
            echo -e "  Time: ${duration}s"
            ;;

        130)
            echo -e "${YELLOW}${BOLD}⚠ GRADLE INTERRUPTED${RESET}"
            echo -e "  Gradle dihentikan dengan Ctrl+C."
            echo -e "  Time: ${duration}s"
            ;;

        *)
            echo -e "${RED}${BOLD}✗ GRADLE FAILED${RESET}"
            echo -e "  Exit code: ${exit_code}"
            echo -e "  Time: ${duration}s"
            echo
            echo -e "${RED}Gradle has chosen violence again. 😹${RESET}"
            ;;

    esac

    echo
    read -n 1 -s -r -p "Press any key to continue..."
    echo
}


# =================================
# Custom Command
# =================================

custom_command() {

    local command
    local action

    while true
    do
        clear

        echo -e "${MAGENTA}${BOLD}=================================${RESET}"
        echo -e "${MAGENTA}${BOLD}        CUSTOM GRADLE COMMAND${RESET}"
        echo -e "${MAGENTA}${BOLD}=================================${RESET}"
        echo

        read -r -p "Enter Gradle command: " command

        if [ -z "$command" ]; then
            echo
            echo -e "${RED}Command tidak boleh kosong.${RESET}"
            sleep 1
            continue
        fi

        while true
        do
            clear

            echo -e "${CYAN}${BOLD}=================================${RESET}"
            echo -e "${CYAN}${BOLD}       COMMAND CONFIRMATION${RESET}"
            echo -e "${CYAN}${BOLD}=================================${RESET}"
            echo

            echo -e "${YELLOW}Command yang akan dijalankan:${RESET}"
            echo
            echo -e "  ${GREEN}./gradlew ${command}${RESET}"
            echo

            echo -e "${BLUE}[N]${RESET} Next / Execute"
            echo -e "${YELLOW}[E]${RESET} Edit"
            echo -e "${RED}[C]${RESET} Cancel"
            echo

            read -n 1 -s -r -p "Select action: " action
            echo

            case "$action" in

                [Nn])
                    run_gradle "$command"
                    return
                    ;;

                [Ee])
                    echo
                    read -r -p "Edit command: " command

                    if [ -z "$command" ]; then
                        echo
                        echo -e "${RED}Command tidak boleh kosong.${RESET}"
                        sleep 1
                        continue
                    fi

                    break
                    ;;

                [Cc])
                    echo
                    echo -e "${YELLOW}Command cancelled.${RESET}"
                    sleep 1
                    return
                    ;;

                *)
                    echo
                    echo -e "${RED}Unknown option: $action${RESET}"
                    sleep 1
                    ;;

            esac
        done
    done
}


# =================================
# Main Menu
# =================================

while true
do
    clear

    echo -e "${MAGENTA}${BOLD}=================================${RESET}"
    echo -e "${MAGENTA}${BOLD}      AVE ADDON DEBUG MENU${RESET}"
    echo -e "${MAGENTA}${BOLD}=================================${RESET}"
    echo
    echo -e " ${GREEN}[R]${RESET} Clean + Build"
    echo -e " ${GREEN}[B]${RESET} Build"
    echo -e " ${GREEN}[I]${RESET} Build + Info"
    echo -e " ${GREEN}[S]${RESET} Build + Stacktrace"
    echo -e " ${GREEN}[Z]${RESET} Compile Java"
    echo -e " ${GREEN}[X]${RESET} Checkstyle"
    echo -e " ${GREEN}[C]${RESET} SpotBugs"
    echo -e " ${GREEN}[L]${RESET} Clean"
    echo -e " ${GREEN}[E]${RESET} Execute Custom Command"
    echo -e " ${GREEN}[Q]${RESET} Quit"
    echo
    echo -e "${CYAN}Good luck bro, debugging time :3${RESET}"
    echo

    read -n 1 -s -r -p "Select action: " key
    echo

    case "$key" in

        [Rr])
            run_gradle "clean build"
            ;;

        [Bb])
            run_gradle "build"
            ;;

        [Ii])
            run_gradle "build --info"
            ;;

        [Ss])
            run_gradle "build --stacktrace"
            ;;

        [Zz])
            run_gradle "compileJava --info"
            ;;

        [Xx])
            run_gradle "checkstyle --info"
            ;;

        [Cc])
            run_gradle "spotbugs --info"
            ;;

        [Ll])
            run_gradle "clean"
            ;;

        [Ee])
            custom_command
            ;;

        [Qq])
            clear
            echo -e "${CYAN}Bye bro.${RESET}"
            exit 0
            ;;

        *)
            echo
            echo -e "${RED}Unknown option:${RESET} $key"
            sleep 1
            ;;

    esac

done
