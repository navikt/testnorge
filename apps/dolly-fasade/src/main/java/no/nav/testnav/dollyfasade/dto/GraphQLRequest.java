package no.nav.testnav.dollyfasade.dto;

import java.util.Map;

public record GraphQLRequest(String query, Map<String, Object> variables) {
}