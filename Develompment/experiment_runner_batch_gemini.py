import os
import time
import re
from google import genai
from google.genai import errors

# --- CONFIGURAÇÃO ---
PROMPTS_DIR = "prompts"
BASE_OUTPUT_DIR = "results_microservices_batch"
STRATEGIES = ["zero-shot.txt", "few-shot.txt", "chain-of-thought.txt"]

# Base path do código-fonte do monolito
BASE_PATH = "spring-petclinic/src/main/java/org/springframework/samples/petclinic"
RESOURCES_PATH = "spring-petclinic/src/main/resources"

MICROSERVICES = {
    "owner-service": {
        "description": "Owner, Pet, Visit management microservice",
        "source_files": [
            f"{BASE_PATH}/owner/OwnerController.java",
            f"{BASE_PATH}/owner/PetController.java",
            f"{BASE_PATH}/owner/VisitController.java",
            f"{BASE_PATH}/owner/Owner.java",
            f"{BASE_PATH}/owner/Pet.java",
            f"{BASE_PATH}/owner/PetType.java",
            f"{BASE_PATH}/owner/Visit.java",
            f"{BASE_PATH}/owner/OwnerRepository.java",
            f"{BASE_PATH}/owner/PetTypeRepository.java",
            f"{BASE_PATH}/owner/PetValidator.java",
            f"{BASE_PATH}/owner/PetTypeFormatter.java",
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
            f"{BASE_PATH}/vet/VetController.java",
            f"{BASE_PATH}/vet/Vet.java",
            f"{BASE_PATH}/vet/Specialty.java",
            f"{BASE_PATH}/vet/Vets.java",
            f"{BASE_PATH}/vet/VetRepository.java",
            f"{BASE_PATH}/system/CacheConfiguration.java",
            f"{BASE_PATH}/model/BaseEntity.java",
            f"{BASE_PATH}/model/NamedEntity.java",
        ],
        "sql_files": [
            f"{RESOURCES_PATH}/db/h2/schema.sql",
            f"{RESOURCES_PATH}/db/h2/data.sql",
        ],
    },
    "system-service": {
        "description": "System/Gateway microservice",
        "source_files": [
            f"{BASE_PATH}/system/WelcomeController.java",
            f"{BASE_PATH}/system/CrashController.java",
            f"{BASE_PATH}/system/WebConfiguration.java",
        ],
        "sql_files": [],
    },
}

def read_file(path):
    if not os.path.exists(path):
        return None
    with open(path, "r", encoding="utf-8") as f:
        return f.read()

def build_domain_context(service_name, service_config):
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
        parts.append("=== SQL FILES FROM MONOLITH ===\n")
        for file_path in service_config["sql_files"]:
            content = read_file(file_path)
            if content:
                parts.append(f"--- MONOLITH FILE: {file_path} ---")
                parts.append(content)
                parts.append("")

    return "\n".join(parts)

def parse_and_save_files(raw_output, output_base_dir):
    file_pattern = re.compile(r"^---\s*FILE:\s*(.+?)\s*---\s*$", re.MULTILINE)
    matches = list(file_pattern.finditer(raw_output))

    if not matches:
        fallback_path = os.path.join(output_base_dir, "raw_output.txt")
        os.makedirs(os.path.dirname(fallback_path), exist_ok=True)
        with open(fallback_path, "w", encoding="utf-8") as f:
            f.write(raw_output)
        return 0

    files_created = 0
    for i, match in enumerate(matches):
        file_path = match.group(1).strip()
        content_start = match.end()
        content_end = matches[i + 1].start() if i + 1 < len(matches) else len(raw_output)
        content = raw_output[content_start:content_end].strip()

        content = re.sub(r"^```\w*\n?", "", content)
        content = re.sub(r"\n?```\s*$", "", content)
        content = content.strip()

        full_path = os.path.join(output_base_dir, file_path)
        os.makedirs(os.path.dirname(full_path), exist_ok=True)

        with open(full_path, "w", encoding="utf-8") as f:
            f.write(content + "\n")

        files_created += 1

    return files_created

def save_log(service_name, strategy, elapsed, files_count, raw_size, tokens_used, is_truncated):
    log_file = os.path.join(BASE_OUTPUT_DIR, "experiment_log.csv")
    entry = f"{service_name},{strategy},{elapsed:.2f},{files_count},{raw_size},{tokens_used},{is_truncated}\n"
    with open(log_file, "a", encoding="utf-8") as f:
        f.write(entry)

def call_gemini_with_retry(client, model_id, prompt, max_retries=3):
    """Executa a chamada da API (SDK Novo) com retentativas e detecta truncamento de tokens"""
    for attempt in range(max_retries):
        try:
            start_time = time.time()
            
            # Chamada usando o novo SDK
            response = client.models.generate_content(
                model=model_id,
                contents=prompt,
            )
            elapsed = time.time() - start_time
            
            tokens_used = response.usage_metadata.total_token_count if response.usage_metadata else 0
            
            # Verificação de truncamento no novo formato
            is_truncated = False
            if response.candidates and response.candidates[0].finish_reason.name == 'MAX_TOKENS':
                is_truncated = True
            
            return response.text, elapsed, tokens_used, is_truncated
            
        except errors.APIError as e:
            # O Erro 429 (Rate Limit) capturado com o novo SDK
            if e.code == 429:
                print(f"\n      [AVISO] Rate Limit atingido (Erro 429). Tentativa {attempt + 1}/{max_retries}.")
                print("      Aguardando 60 segundos antes de tentar novamente...")
                time.sleep(60)
            else:
                print(f"\n      [ERRO DA API] Código {e.code}: {e.message}")
                break
        except Exception as e:
            print(f"\n      [ERRO FATAL] Falha inesperada: {e}")
            break
            
    return None, 0, 0, False

def main():
    print("=" * 60)
    print(" MIGRAÇÃO MONOLITO → MICROSSERVIÇOS (BATCH COMPLETO)")
    print("=" * 60)

    # O novo SDK puxa a variável GEMINI_API_KEY automaticamente do ambiente!
    if not os.environ.get("GEMINI_API_KEY"):
        print("\n[ERRO CRÍTICO] Variável GEMINI_API_KEY não encontrada.")
        print("Execute: export GEMINI_API_KEY='sua_chave_aqui'")
        return
        
    # Inicializa o cliente do novo SDK
    client = genai.Client()
    
    # IMPORTANTE: Usando uma versão fixada para evitar o erro 404
    MODEL_ID = 'gemini-2.5-flash' 

    os.makedirs(BASE_OUTPUT_DIR, exist_ok=True)
    log_file = os.path.join(BASE_OUTPUT_DIR, "experiment_log.csv")
    if not os.path.exists(log_file):
        with open(log_file, "w", encoding="utf-8") as f:
            f.write("Microservice,Strategy,Time(s),FilesGenerated,RawOutputSize(chars),TotalTokens,Truncated\n")

    for service_name, service_config in MICROSERVICES.items():
        print(f"\n{'='*60}")
        print(f" MICROSSERVIÇO: {service_name}")
        print(f"{'='*60}")

        domain_context = build_domain_context(service_name, service_config)

        for strategy_file in STRATEGIES:
            strategy_name = strategy_file.replace(".txt", "")
            print(f"\n  >>> Estratégia: {strategy_name.upper()}")

            prompt_content = read_file(os.path.join(PROMPTS_DIR, strategy_file))
            if not prompt_content:
                print(f"  [ERRO] Prompt não encontrado: {strategy_file}")
                continue

            instruction = (
                f"Generate a complete Spring Boot microservice project for '{service_name}'. "
                f"Output ALL files using the marker format '--- FILE: path/to/File.ext ---'. "
                f"Include: pom.xml, Application class, application.properties, entities, "
                f"repositories, REST controllers, DTOs, schema.sql, and data.sql."
            )

            full_prompt = (
                f"{prompt_content}\n\n"
                f"IMPORTANT: Generate a complete microservice project for the domain described below.\n"
                f"The microservice name is: {service_name}\n"
                f"{instruction}\n\n"
                f"{domain_context}\n"
            )

            service_output_dir = os.path.join(BASE_OUTPUT_DIR, strategy_name, service_name)
            raw_output_file = os.path.join(service_output_dir, "_raw_output.txt")

            print(f"      Processando com Gemini...", end="", flush=True)
            
            raw_output, elapsed, tokens_used, is_truncated = call_gemini_with_retry(client, MODEL_ID, full_prompt)

            if raw_output:
                os.makedirs(service_output_dir, exist_ok=True)
                with open(raw_output_file, "w", encoding="utf-8") as f:
                    f.write(raw_output)

                files_created = parse_and_save_files(raw_output, service_output_dir)
                save_log(service_name, strategy_name, elapsed, files_created, len(raw_output), tokens_used, is_truncated)
                
                print(f" [OK] ({elapsed:.1f}s, {files_created} arquivos, {tokens_used} tokens)")
                
                if is_truncated:
                    print(f"      [ALERTA!] Resposta cortada no limite máximo de tokens! Código gerado está incompleto.")
            else:
                print(f" [FALHOU] Não foi possível obter resposta após as tentativas.")

            print("      Aguardando 35s para evitar Rate Limit na próxima chamada...")
            time.sleep(35)

    print("\n[CONCLUÍDO] Todos os experimentos foram finalizados.")

if __name__ == "__main__":
    main()