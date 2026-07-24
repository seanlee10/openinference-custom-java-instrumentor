package com.example.demo;

import com.example.openinference.core.OpenInferenceAttributes.Kind;
import com.example.openinference.core.Traced;
import org.springframework.stereotype.Service;

/**
 * A mock "tool" — stands in for a DB/CRM lookup. The aspect captures the
 * customerId argument as input.value and the return as output.value.
 */
@Service
public class ToolService {

    @Traced(kind = Kind.TOOL, name = "lookup_customer")
    public String lookupCustomer(String customerId) {
        // Mock lookup — no real datastore.
        return "Acme Corp (tier: gold)";
    }
}
