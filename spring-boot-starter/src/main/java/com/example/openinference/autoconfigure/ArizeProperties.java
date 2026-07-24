package com.example.openinference.autoconfigure;

import com.example.openinference.core.ArizeTracing;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Bound from application.yml / environment:
 *
 * <pre>
 * arize:
 *   space-id: ${ARIZE_SPACE_ID}
 *   api-key: ${ARIZE_API_KEY}
 *   project-name: my-service
 *   model-version: v1          # optional
 *   endpoint: https://otlp.arize.com/v1   # optional; override for EU / on-prem collector
 *   enabled: true              # optional; set false to disable tracing entirely
 * </pre>
 */
@ConfigurationProperties(prefix = "arize")
public class ArizeProperties {

    private boolean enabled = true;
    private String spaceId;
    private String apiKey;
    private String projectName;
    private String modelVersion = "v1";
    private String endpoint = ArizeTracing.DEFAULT_ENDPOINT;

    /** Static attributes stamped onto every span, e.g. arize.default-attributes."metadata.environment": prod */
    private java.util.Map<String, String> defaultAttributes = new java.util.LinkedHashMap<>();

    public java.util.Map<String, String> getDefaultAttributes() { return defaultAttributes; }
    public void setDefaultAttributes(java.util.Map<String, String> defaultAttributes) { this.defaultAttributes = defaultAttributes; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public String getSpaceId() { return spaceId; }
    public void setSpaceId(String spaceId) { this.spaceId = spaceId; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }

    public String getModelVersion() { return modelVersion; }
    public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
}
