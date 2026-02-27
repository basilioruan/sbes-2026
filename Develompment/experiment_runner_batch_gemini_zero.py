import os
import time
import re
from google import genai
from google.genai import errors

# --- CONFIGURAÇÃO ESPECÍFICA ---
PROMPTS_DIR = "prompts"
BASE_OUTPUT_DIR = "results_microservices_batch"
STRATEGY_NAME = "zero-shot"
STRATEGY_FILE = "zero-shot.txt"
SERVICE_NAME = "owner-service"
MODEL_ID = 'gemini-2.5-flash'

BASE_PATH = "spring-petclinic/src/main/java/org/springframework/samples/petclinic"
RESOURCES_PATH = "spring-petclinic/src/main/resources"

SERVICE_CONFIG = {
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

def call_gemini(client, model_id, prompt):
    try:
        start_time = time.time()
        response = client.models.generate_content(
            model=model_id,
            contents=prompt,
        )
        elapsed = time.time() - start_time
        tokens_used = response.usage_metadata.total_token_count if response.usage_metadata else 0
        
        is_truncated = False
        if response.candidates and response.candidates[0].finish_reason.name == 'MAX_TOKENS':
            is_truncated = True
            
        return response.text, elapsed, tokens_used, is_truncated
        
    except errors.APIError as e:
        print(f"\n      [ERRO DA API] Código {e.code}: {e.message}")
    except Exception as e:
        print(f"\n      [ERRO FATAL] Falha inesperada: {e}")
        
    return None, 0, 0, False

def main():
    print("=" * 60)
    print(f" RE-EXECUTANDO: {SERVICE_NAME} | Estratégia: {STRATEGY_NAME.upper()}")
    print("=" * 60)

    if not os.environ.get("GEMINI_API_KEY"):
        print("\n[ERRO CRÍTICO] Variável GEMINI_API_KEY não encontrada.")
        return
        
    client = genai.Client()
    
    domain_context = build_domain_context(SERVICE_NAME, SERVICE_CONFIG)
    prompt_content = read_file(os.path.join(PROMPTS_DIR, STRATEGY_FILE))
    
    if not prompt_content:
        print(f"  [ERRO] Arquivo de prompt não encontrado: {os.path.join(PROMPTS_DIR, STRATEGY_FILE)}")
        return

    instruction = (
        f"Generate a complete Spring Boot microservice project for '{SERVICE_NAME}'. "
        f"Output ALL files using the marker format '--- FILE: path/to/File.ext ---'. "
        f"Include: pom.xml, Application class, application.properties, entities, "
        f"repositories, REST controllers, DTOs, schema.sql, and data.sql."
    )

    full_prompt = (
        f"{prompt_content}\n\n"
        f"IMPORTANT: Generate a complete microservice project for the domain described below.\n"
        f"The microservice name is: {SERVICE_NAME}\n"
        f"{instruction}\n\n"
        f"{domain_context}\n"
    )

    service_output_dir = os.path.join(BASE_OUTPUT_DIR, STRATEGY_NAME, SERVICE_NAME)
    raw_output_file = os.path.join(service_output_dir, "_raw_output.txt")

    print(f"      Enviando para o Gemini ({MODEL_ID})...", end="", flush=True)
    
    raw_output, elapsed, tokens_used, is_truncated = call_gemini(client, MODEL_ID, full_prompt)

    if raw_output:
        os.makedirs(service_output_dir, exist_ok=True)
        with open(raw_output_file, "w", encoding="utf-8") as f:
            f.write(raw_output)

        files_created = parse_and_save_files(raw_output, service_output_dir)
        
        print(f" [OK] ({elapsed:.1f}s, {files_created} arquivos, {tokens_used} tokens)")
        
        if is_truncated:
            print(f"      [ALERTA!] Resposta cortada no limite máximo de tokens! Código gerado está incompleto.")
            
        print("\nEstrutura gerada:")
        for root, dirs, files in os.walk(service_output_dir):
            for fname in sorted(files):
                if fname.startswith("_"):
                    continue
                rel = os.path.relpath(os.path.join(root, fname), service_output_dir)
                print(f"        📄 {rel}")
    else:
        print(f" [FALHOU] Não foi possível obter resposta.")

if __name__ == "__main__":
    main()