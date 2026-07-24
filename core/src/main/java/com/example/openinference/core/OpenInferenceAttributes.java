package com.example.openinference.core;

/**
 * OpenInference semantic convention attribute keys.
 * Reference: https://github.com/Arize-ai/openinference/blob/main/spec/semantic_conventions.md
 */
public final class OpenInferenceAttributes {

    private OpenInferenceAttributes() {}

    public static final String SPAN_KIND = "openinference.span.kind";

    public static final String INPUT_VALUE = "input.value";
    public static final String INPUT_MIME_TYPE = "input.mime_type";
    public static final String OUTPUT_VALUE = "output.value";
    public static final String OUTPUT_MIME_TYPE = "output.mime_type";

    public static final String LLM_MODEL_NAME = "llm.model_name";
    public static final String LLM_PROVIDER = "llm.provider";
    public static final String LLM_SYSTEM = "llm.system";
    public static final String LLM_INVOCATION_PARAMETERS = "llm.invocation_parameters";

    public static final String TOKEN_COUNT_PROMPT = "llm.token_count.prompt";
    public static final String TOKEN_COUNT_COMPLETION = "llm.token_count.completion";
    public static final String TOKEN_COUNT_TOTAL = "llm.token_count.total";

    public static String inputMessageRole(int i)    { return "llm.input_messages." + i + ".message.role"; }
    public static String inputMessageContent(int i) { return "llm.input_messages." + i + ".message.content"; }
    public static String outputMessageRole(int i)    { return "llm.output_messages." + i + ".message.role"; }
    public static String outputMessageContent(int i) { return "llm.output_messages." + i + ".message.content"; }

    /** OpenInference span kinds. */
    public enum Kind {
        LLM, AGENT, CHAIN, TOOL, RETRIEVER, RERANKER, EMBEDDING, GUARDRAIL, EVALUATOR, PROMPT
    }
}
