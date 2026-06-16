#!/bin/bash

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
CYAN='\033[0;36m'
NC='\033[0m'

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

clear
echo -e "${GREEN}============================================${NC}"
echo -e "${GREEN}    WAGYU SUITE - Web Security Toolkit${NC}"
echo -e "${GREEN}============================================${NC}"
echo ""

while true; do
    echo -e "${CYAN}[1]${NC} Compilar o projeto"
    echo -e "${CYAN}[2]${NC} Abrir UI Desktop (padrao)"
    echo -e "${CYAN}[3]${NC} Rodar API Server (porta 8090)"
    echo -e "${CYAN}[4]${NC} Rodar testes"
    echo -e "${CYAN}[0]${NC} Sair"
    echo ""
    read -p "Escolha [2]: " choice

    if [ -z "$choice" ]; then choice=2; fi

    case $choice in
        1)
            echo ""
            echo -e "${YELLOW}[INFO] Compilando projeto...${NC}"
            cd "$SCRIPT_DIR"
            mvn clean install -DskipTests
            if [ $? -ne 0 ]; then
                echo -e "${RED}[ERRO] Falha na compilacao!${NC}"
            else
                echo -e "${GREEN}[OK] Projeto compilado com sucesso!${NC}"
            fi
            read -p "Pressione Enter..."
            ;;
        2)
            echo ""
            echo -e "${YELLOW}[INFO] Iniciando Wagyu Suite UI...${NC}"
            cd "$SCRIPT_DIR"

            JAVAFX_MODS=""
            if [ -d "$SCRIPT_DIR/javafx-sdk-21.0.2/lib" ]; then
                JAVAFX_MODS="$SCRIPT_DIR/javafx-sdk-21.0.2/lib"
            fi

            CP="wagyu-ui/target/classes:wagyu-core/target/classes:wagyu-proxy/target/classes:wagyu-repeater/target/classes:wagyu-intruder/target/classes:wagyu-scanner/target/classes:wagyu-collaborator/target/classes"

            # Add jar dependencies
            for jar in wagyu-ui/target/lib/*.jar; do
                [ -f "$jar" ] && CP="$CP:$jar"
            done

            if [ -n "$JAVAFX_MODS" ]; then
                java --module-path "$JAVAFX_MODS" -cp "$CP" com.wagyu.ui.WagyuUIApplication
            else
                mvn spring-boot:run -pl wagyu-ui -q 2>/dev/null || java -cp "$CP" com.wagyu.ui.WagyuUIApplication
            fi
            read -p "Pressione Enter..."
            ;;
        3)
            echo ""
            echo -e "${YELLOW}[INFO] Iniciando Wagyu API Server na porta 8090...${NC}"
            cd "$SCRIPT_DIR/wagyu-api"
            mvn spring-boot:run
            read -p "Pressione Enter..."
            ;;
        4)
            echo ""
            echo -e "${YELLOW}[INFO] Rodando testes...${NC}"
            cd "$SCRIPT_DIR"
            mvn test
            read -p "Pressione Enter..."
            ;;
        0)
            echo -e "${GREEN}Saindo...${NC}"
            exit 0
            ;;
        *)
            echo -e "${RED}Opcao invalida!${NC}"
            read -p "Pressione Enter..."
            ;;
    esac
done
