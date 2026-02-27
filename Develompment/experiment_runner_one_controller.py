import os
import subprocess
import time
import re

# --- CONFIGURAÇÃO ---
PROMPTS_DIR = "prompts"
OUTPUT_DIR = "results_microservice_single"
STRATEGIES = ["zero-shot.txt", "few-shot.txt", "chain-of-thought.txt"]

# Base path do código-fonte do monolito
BASE_PATH = "spring-petclinic/src/main/java/org/springframework/samples/petclinic"
RESOURCES_PATH = "spring-petclinic/src/main/resources"

# Microsserviço alvo para execução individual (ajuste conforme necessário)
TARGET_SERVICE = "owner-service"
TARGET_CONFIG = {
    "description": "Owner, Pet, Visit management microservice",
    "source_files": [
        # Controllers
        f"{BASE_PATH}/owner/OwnerController.java",
        f"{BASE_PATH}/owner/PetController.java",
        f"{BASE_PATH}/owner/VisitController.java",
        # Entities
        f"{BASE_PATH}/owner/Owner.java",
        f"{BASE_PATH}/owner/Pet.java",
        f"{BASE_PATH}/owner/PetType.java",
        f"{BASE_PATH}/owner/Visit.java",
        # Repositories
        f"{BASE_PATH}/owner/OwnerRepository.java",
        f"{BASE_PATH}/owner/PetTypeRepository.java",
        # Validators / Formatters
        f"{BASE_PATH}/owner/PetValidator.java",
        f"{BASE_PATH}/owner/PetTypeFormatter.java",
        # Base model classes (shared in monolith)
        f"{BASE_PATH}/model/BaseEntity.java",
        f"{BASE_PATH}/model/NamedEntity.java",
        f"{BASE_PATH}/model/Person.java",
    ],
    "sql_files": [
        f"{RESOURCES_PATH}/db/h2/schema.sql",
        f"{RESOURCES_PATH}/db/h2/data.sql",
    ],
}


def read_file(path):
    """Lê um arquivo e retorna seu conteúdo, ou None se não existir."""
    if not os.path.exists(path):
        print(f"  [AVISO] Arquivo não encontrado: {path}")
        return None
    with open(path, "r", encoding="utf-8") as f:
        return f.read()


def build_domain_context(service_name, service_config):
    """
    Monta o contexto completo do domínio: todos os arquivos-fonte Java e SQL
    concatenados com cabeçalhos indicando o nome original de cada arquivo.
    """
    parts = []
    parts.append(f"=== MICROSERVICE TARGET: {service_name} ===")
    parts.append(f"Description: {service_config['description']}\n")

    parts.append("=== JAVA SOURCE FILES FROM MONOLITH ===\n")
    for file_path in service_config["source_files"]:
        content = read_file(file_path)
        if content:
            parts.append(f"--- MONOLITH FILE: {file_path} ---")
            parts.append(content)
            parts.append("")

    if service_config.get("sql_files"):
        parts.append("=== SQL FILES FROM MONOLITH (for reference) ===\n")
        for file_path in service_config["sql_files"]:
            content = read_file(file_path)
            if content:
                parts.append(f"--- MONOLITH FILE: {file_path} ---")
                parts.append(content)
                parts.append("")

    return "\n".join(parts)


def parse_and_save_files(raw_output, output_base_dir):
    """
    Parseia o output do LLM que usa marcadores '--- FILE: path/to/File.ext ---'
    e salva cada arquivo na estrutura de pastas correspondente.
    Retorna o número de arquivos criados.
    """
    file_pattern = re.compile(r"^---\s*FILE:\s*(.+?)\s*---\s*$", re.MULTILINE)
    matches = list(file_pattern.finditer(raw_output))

    if not matches:
        fallback_path = os.path.join(output_base_dir, "raw_output.txt")
        os.makedirs(os.path.dirname(fallback_path), exist_ok=True)
        with open(fallback_path, "w", encoding="utf-8") as f:
            f.write(raw_output)
        print(f"    [AVISO] Nenhum marcador '--- FILE: ---' encontrado. Salvo como raw_output.txt")
        return 0

    files_created = 0
    for i, match in enumerate(matches):
        file_path = match.group(1).strip()
        content_start = match.end()
        content_end = matches[i + 1].start() if i + 1 < len(matches) else len(raw_output)
        content = raw_output[content_start:content_end].strip()

        # Remove possíveis blocos de código markdown
        content = re.sub(r"^```\w*\n?", "", content)
        content = re.sub(r"\n?```\s*$", "", content)
        content = content.strip()

        full_path = os.path.join(output_base_dir, file_path)
        os.makedirs(os.path.dirname(full_path), exist_ok=True)

        with open(full_path, "w", encoding="utf-8") as f:
            f.write(content + "\n")

        files_created += 1

    return files_created


def save_log(strategy, elapsed, files_count, raw_size):
    """Salva métricas de execução no log."""
    log_file = os.path.join(OUTPUT_DIR, "experiment_log.txt")
    entry = (
        f"Service: {TARGET_SERVICE} | Strategy: {strategy} | "
        f"Time: {elapsed:.2f}s | Files: {files_count} | OutputSize: {raw_size} chars\n"
    )
    with open(log_file, "a", encoding="utf-8") as f:
        f.write(entry)


def main():
    print("=" * 60)
    print(f" MIGRAÇÃO INDIVIDUAL: {TARGET_SERVICE}")
    print("=" * 60)

    # 1. Validar que os arquivos-fonte existem
    existing_files = [f for f in TARGET_CONFIG["source_files"] if os.path.exists(f)]
    if not existing_files:
        print(f"[ERRO CRÍTICO] Nenhum arquivo-fonte encontrado para {TARGET_SERVICE}")
        return

    os.makedirs(OUTPUT_DIR, exist_ok=True)

    # 2. Montar contexto do domínio
    domain_context = build_domain_context(TARGET_SERVICE, TARGET_CONFIG)
    print(f"  Arquivos-fonte coletados: {len(existing_files)}")

    # 3. Loop das Estratégias
    for strategy_file in STRATEGIES:
        strategy_name = strategy_file.replace(".txt", "")
        print(f"\n>>> Executando Estratégia: {strategy_name.upper()}...")

        # A. Ler prompt
        prompt_content = read_file(os.path.join(PROMPTS_DIR, strategy_file))
        if not prompt_content:
            continue

        # B. Montar contexto completo
        temp_context_file = f"temp_context_{TARGET_SERVICE}_{strategy_name}.txt"
        full_context = (
            f"{prompt_content}\n\n"
            f"IMPORTANT: Generate a complete microservice project for the domain described below.\n"
            f"The microservice name is: {TARGET_SERVICE}\n"
            f"Use the file marker format '--- FILE: path/to/File.ext ---' to delimit each file.\n\n"
            f"{domain_context}\n"
        )

        with open(temp_context_file, "w", encoding="utf-8") as f:
            f.write(full_context)

        # C. Definir saída — pasta por estratégia dentro do output dir
        strategy_output_dir = os.path.join(OUTPUT_DIR, strategy_name, TARGET_SERVICE)
        os.makedirs(strategy_output_dir, exist_ok=True)
        raw_output_file = os.path.join(strategy_output_dir, "_raw_output.txt")

        # D. Comando
        command = [
            "acli", "rovodev", "run",
            "--yolo",
            "--output-file", raw_output_file,
            (
                f"Read the full context from {temp_context_file}. "
                f"Generate a complete Spring Boot microservice project for '{TARGET_SERVICE}'. "
                f"Output ALL files using the marker format '--- FILE: path/to/File.ext ---'. "
                f"Include: pom.xml, Application class, application.properties, entities, "
                f"repositories, REST controllers, DTOs, schema.sql, and data.sql."
            ),
        ]

        print(f"   [INFO] Enviando para o Rovo Dev...")
        start_time = time.time()

        try:
            result = subprocess.run(command, capture_output=True, text=True)
            elapsed = time.time() - start_time

            if result.returncode == 0 and os.path.exists(raw_output_file):
                raw_output = read_file(raw_output_file)
                raw_size = len(raw_output) if raw_output else 0

                # E. Parsear e salvar na estrutura de pastas
                files_created = parse_and_save_files(raw_output, strategy_output_dir)

                save_log(strategy_name, elapsed, files_created, raw_size)
                print(f"   [SUCESSO] {elapsed:.2f}s | {files_created} arquivos gerados")

                # Listar arquivos criados
                if files_created > 0:
                    for root, dirs, files in os.walk(strategy_output_dir):
                        for fname in sorted(files):
                            if fname.startswith("_"):
                                continue
                            rel = os.path.relpath(
                                os.path.join(root, fname), strategy_output_dir
                            )
                            print(f"      📄 {rel}")
            else:
                print(f"   [FALHA] Erro: {(result.stderr or '')[:100]}")

        except Exception as e:
            print(f"   [EXCEÇÃO] {e}")

        # F. Limpeza
        if os.path.exists(temp_context_file):
            os.remove(temp_context_file)

    # --- RESUMO ---
    print(f"\n{'='*60}")
    print(" FIM DA EXECUÇÃO")
    print(f"{'='*60}")
    print(f"Resultados em: {OUTPUT_DIR}/")
    print(f"Estrutura:")
    for strategy_file in STRATEGIES:
        strategy_name = strategy_file.replace(".txt", "")
        sdir = os.path.join(OUTPUT_DIR, strategy_name, TARGET_SERVICE)
        fcount = sum(len(files) for _, _, files in os.walk(sdir) if files) if os.path.exists(sdir) else 0
        print(f"  📁 {strategy_name}/{TARGET_SERVICE}/ ({fcount} arquivos)")


if __name__ == "__main__":
    main()
