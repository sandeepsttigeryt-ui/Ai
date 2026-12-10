package com.example.data

import com.example.model.LocalModelSpec

object LocalModelCatalog {
  val models: List<LocalModelSpec> = listOf(
    LocalModelSpec(
      id = "gemma_3_1b",
      name = "Gemma 3 1B Instruct",
      family = "Gemma",
      quantization = "Q4_K_M",
      description = "General-purpose intelligent assistant with fluent English, Hindi/Hinglish comprehension, helpful explanations, and natural conversational tone.",
      licenseName = "Gemma Terms of Use",
      downloadUrl = "https://huggingface.co/unsloth/gemma-3-1b-it-GGUF/resolve/main/gemma-3-1b-it-Q4_K_M.gguf",
      fileName = "gemma-3-1b-it-Q4_K_M.gguf",
      expectedSizeBytes = 806_058_272L,
      minRamGb = 3.5f,
      recommendedContext = 2048,
      strengths = listOf("General Assistant", "Natural Tone", "Fast")
    ),
    LocalModelSpec(
      id = "qwen_2_5_1_5b",
      name = "Qwen 2.5 1.5B Instruct",
      family = "Qwen",
      quantization = "Q4_K_M",
      description = "High-accuracy reasoning, multilingual Hindi/English/Hinglish conversations, structured explanations, and clean code generation.",
      licenseName = "Apache 2.0",
      downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
      fileName = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
      expectedSizeBytes = 1_117_320_736L,
      minRamGb = 4.0f,
      recommendedContext = 2048,
      strengths = listOf("Hindi & Hinglish", "Coding", "Reasoning")
    ),
    LocalModelSpec(
      id = "phi_3_5_mini",
      name = "Phi 3.5 Mini Instruct",
      family = "Phi",
      quantization = "Q4_K_M",
      description = "Microsoft Phi-3.5 reasoning powerhouse for deep analysis, step-by-step problem solving, and technical writing.",
      licenseName = "MIT License",
      downloadUrl = "https://huggingface.co/bartowski/Phi-3.5-mini-instruct-GGUF/resolve/main/Phi-3.5-mini-instruct-Q4_K_M.gguf",
      fileName = "Phi-3.5-mini-instruct-Q4_K_M.gguf",
      expectedSizeBytes = 2_393_232_672L,
      minRamGb = 5.5f,
      recommendedContext = 2048,
      strengths = listOf("Deep Reasoning", "Tutorials", "Writing")
    ),
    LocalModelSpec(
      id = "smollm2_360m",
      name = "SmolLM2 360M Instruct",
      family = "SmolLM",
      quantization = "Q8_0",
      description = "Ultra-lightweight, fast, resource-efficient local AI ideal for low-RAM devices, quick answers, and instant offline command parsing.",
      licenseName = "Apache 2.0",
      downloadUrl = "https://huggingface.co/HuggingFaceTB/SmolLM2-360M-Instruct-GGUF/resolve/main/smollm2-360m-instruct-q8_0.gguf",
      fileName = "smollm2-360m-instruct-q8_0.gguf",
      expectedSizeBytes = 386_404_992L,
      minRamGb = 2.5f,
      recommendedContext = 2048,
      strengths = listOf("Low RAM", "Fastest Download", "Battery Friendly")
    )
  )

  fun findById(id: String): LocalModelSpec? = models.firstOrNull { it.id == id }
}
