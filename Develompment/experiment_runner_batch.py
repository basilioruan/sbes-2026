import os
import subprocess
import time
import re

# --- CONFIGURAÇÃO ---
PROMPTS_DIR = "prompts"
BASE_OUTPUT_DIR = "results_microservices_batch"
STRATEGIES = ["zero-shot.txt", "few-shot.txt", "chain-of-thought.txt"]

# Base path do código-fonte do monolito
BASE_PATH = "spring-petclinic/src/main/java/org/springframework/samples/petclinic"
RESOURCES_PATH = "spring-petclinic/src/main/resources"

# Definição dos microsserviços (domínios) e seus arquivos-fonte no monolito
MICROSERVICES = {
    "owner-service": {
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
    },
    "vet-service": {
        "description": "Veterinarian management microservice",
        "source_files": [
            # Controller
            f"{BASE_PATH}/vet/VetController.java",
            # Entities
            f"{BASE_PATH}/vet/Vet.java",
            f"{BASE_PATH}/vet/Specialty.java",
            f"{BASE_PATH}/vet/Vets.java",
            # Repository
            f"{BASE_PATH}/vet/VetRepository.java",
            # Configuration
            f"{BASE_PATH}/system/CacheConfiguration.java",
            # Base model classes (shared in monolith)
            f"{BASE_PATH}/model/BaseEntity.java",
            f"{BASE_PATH}/model/NamedEntity.java",
        ],
        "sql_files": [
            f"{RESOURCES_PATH}/db/h2/schema.sql",
            f"{RESOURCES_PATH}/db/h2/data.sql",
        ],
    },
    "system-service": {
        "description": "System/Gateway microservice (welcome, crash/diagnostics)",
        "source_files": [
            # Controllers
            f"{BASE_PATH}/system/WelcomeController.java",
            f"{BASE_PATH}/system/CrashController.java",
            # Configuration
            f"{BASE_PATH}/system/WebConfiguration.java",
        ],
        "sql_files": [],
    },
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
            filename = os.path.basename(file_path)
            parts.append(f"--- MONOLITH FILE: {file_path} ---")
            parts.append(content)
            parts.append("")  # blank line separator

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
    # Pattern para capturar os marcadores de arquivo
    file_pattern = re.compile(r"^---\s*FILE:\s*(.+?)\s*---\s*$", re.MULTILINE)

    # Encontrar todas as posições dos marcadores
    matches = list(file_pattern.finditer(raw_output))

    if not matches:
        # Fallback: salvar o output inteiro em um arquivo único
        fallback_path = os.path.join(output_base_dir, "raw_output.txt")
        os.makedirs(os.path.dirname(fallback_path), exist_ok=True)
        with open(fallback_path, "w", encoding="utf-8") as f:
            f.write(raw_output)
        print(f"    [AVISO] Nenhum marcador '--- FILE: ---' encontrado. Salvo como raw_output.txt")
        return 0

    files_created = 0
    for i, match in enumerate(matches):
        file_path = match.group(1).strip()
        # Conteúdo vai do fim deste marcador até o início do próximo (ou fim do texto)
        content_start = match.end()
        content_end = matches[i + 1].start() if i + 1 < len(matches) else len(raw_output)
        content = raw_output[content_start:content_end].strip()

        # Remove possíveis blocos de código markdown (```java ... ```)
        content = re.sub(r"^```\w*\n?", "", content)
        content = re.sub(r"\n?```\s*$", "", content)
        content = content.strip()

        # Montar caminho completo e salvar
        full_path = os.path.join(output_base_dir, file_path)
        os.makedirs(os.path.dirname(full_path), exist_ok=True)

        with open(full_path, "w", encoding="utf-8") as f:
            f.write(content + "\n")

        files_created += 1

    return files_created


def save_log(service_name, strategy, elapsed, files_count, raw_size):
    """Salva métricas de execução no log CSV."""
    log_file = os.path.join(BASE_OUTPUT_DIR, "experiment_log.csv")
    entry = f"{service_name},{strategy},{elapsed:.2f},{files_count},{raw_size}\n"
    with open(log_file, "a", encoding="utf-8") as f:
        f.write(entry)


def main():
    print("=" * 60)
    print(" MIGRAÇÃO MONOLITO → MICROSSERVIÇOS (BATCH COMPLETO)")
    print("=" * 60)

    # Criar diretório base
    os.makedirs(BASE_OUTPUT_DIR, exist_ok=True)

    # Cabeçalho do Log CSV
    log_file = os.path.join(BASE_OUTPUT_DIR, "experiment_log.csv")
    with open(log_file, "w", encoding="utf-8") as f:
        f.write("Microservice,Strategy,Time(s),FilesGenerated,RawOutputSize(chars)\n")

    # Criar estrutura de pastas: estratégia / microsserviço
    for strategy_file in STRATEGIES:
        strategy_name = strategy_file.replace(".txt", "")
        for service_name in MICROSERVICES:
            service_dir = os.path.join(BASE_OUTPUT_DIR, strategy_name, service_name)
            os.makedirs(service_dir, exist_ok=True)

    # --- LOOP PRINCIPAL ---
    for service_name, service_config in MICROSERVICES.items():
        print(f"\n{'='*60}")
        print(f" MICROSSERVIÇO: {service_name}")
        print(f" {service_config['description']}")
        print(f"{'='*60}")

        # Montar o contexto completo do domínio
        domain_context = build_domain_context(service_name, service_config)
        source_file_count = sum(
            1 for f in service_config["source_files"] if os.path.exists(f)
        )
        print(f"  Arquivos-fonte do monolito coletados: {source_file_count}")

        # Loop pelas estratégias de prompt
        for strategy_file in STRATEGIES:
            strategy_name = strategy_file.replace(".txt", "")
            print(f"\n  >>> Estratégia: {strategy_name.upper()}")

            # A. Ler o prompt da estratégia
            prompt_content = read_file(os.path.join(PROMPTS_DIR, strategy_file))
            if not prompt_content:
                print(f"  [ERRO] Prompt não encontrado: {strategy_file}")
                continue

            # B. Montar o contexto completo (prompt + código do domínio)
            temp_context_file = f"temp_{service_name}_{strategy_name}.txt"

            full_context = (
                f"{prompt_content}\n\n"
                f"IMPORTANT: Generate a complete microservice project for the domain described below.\n"
                f"The microservice name is: {service_name}\n"
                f"Use the file marker format '--- FILE: path/to/File.ext ---' to delimit each file.\n\n"
                f"{domain_context}\n"
            )

            with open(temp_context_file, "w", encoding="utf-8") as f:
                f.write(full_context)

            # C. Definir diretório de saída para este microsserviço/estratégia
            service_output_dir = os.path.join(
                BASE_OUTPUT_DIR, strategy_name, service_name
            )
            raw_output_file = os.path.join(service_output_dir, "_raw_output.txt")

            # D. Executar Rovo Dev
            command = [
                "acli", "rovodev", "run",
                "--yolo",
                "--output-file", raw_output_file,
                (
                    f"Read the full context from {temp_context_file}. "
                    f"Generate a complete Spring Boot microservice project for '{service_name}'. "
                    f"Output ALL files using the marker format '--- FILE: path/to/File.ext ---'. "
                    f"Include: pom.xml, Application class, application.properties, entities, "
                    f"repositories, REST controllers, DTOs, schema.sql, and data.sql."
                ),
            ]

            print(f"      Enviando para o Rovo Dev...", end="", flush=True)
            start_time = time.time()

            try:
                result = subprocess.run(command, capture_output=True, text=True)
                elapsed = time.time() - start_time

                if result.returncode == 0 and os.path.exists(raw_output_file):
                    raw_output = read_file(raw_output_file)
                    raw_size = len(raw_output) if raw_output else 0

                    # E. Parsear o output e criar a estrutura de pastas
                    files_created = parse_and_save_files(raw_output, service_output_dir)

                    save_log(service_name, strategy_name, elapsed, files_created, raw_size)
                    print(f" [OK] ({elapsed:.1f}s, {files_created} arquivos gerados)")

                    # Listar os arquivos criados
                    if files_created > 0:
                        for root, dirs, files in os.walk(service_output_dir):
                            for fname in sorted(files):
                                if fname.startswith("_"):
                                    continue
                                rel = os.path.relpath(
                                    os.path.join(root, fname), service_output_dir
                                )
                                print(f"        📄 {rel}")
                else:
                    stderr_preview = (result.stderr or "")[:100]
                    print(f" [ERRO] returncode={result.returncode} | {stderr_preview}")

            except Exception as e:
                print(f" [EXCEÇÃO] {e}")

            # F. Limpeza do arquivo temporário
            if os.path.exists(temp_context_file):
                os.remove(temp_context_file)

    # --- RESUMO FINAL ---
    print(f"\n{'='*60}")
    print(" MIGRAÇÃO COMPLETA")
    print(f"{'='*60}")
    print(f"Resultados em: {BASE_OUTPUT_DIR}/")
    print(f"Log de métricas: {log_file}")
    print("\nEstrutura gerada:")
    for strategy_file in STRATEGIES:
        strategy_name = strategy_file.replace(".txt", "")
        print(f"  📁 {strategy_name}/")
        for service_name in MICROSERVICES:
            service_dir = os.path.join(BASE_OUTPUT_DIR, strategy_name, service_name)
            file_count = sum(
                len(files)
                for _, _, files in os.walk(service_dir)
                if files
            )
            print(f"      📁 {service_name}/ ({file_count} arquivos)")


if __name__ == "__main__":
    main()
