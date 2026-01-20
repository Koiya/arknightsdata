package com.koiya.arknightsdata.components;


import java.io.IOException;
import java.util.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.ArrayNode;


@Component
public class FetchOperatorData {
    
    // Standalone test method
    public static void main(String[] args) {
        FetchOperatorData parseData = new FetchOperatorData();
        System.out.println(parseData.fetchOperatorList().toPrettyString());
        // System.out.println("Test Result: " + result.get("char_2025_shu"));
    }

    public JsonNode fetchOperatorList(){
        String dataURL = "https://raw.githubusercontent.com/Kengxxiao/ArknightsGameData_YoStar/refs/heads/main/en_US/gamedata/excel/character_table.json";
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(dataURL))
                .GET()
                .header("User-Agent", "Mozilla/5.0")
                .build();
        try {
                    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                    System.out.println("Status Code: " + response.statusCode());
                    String data = response.body();
					ObjectMapper mapper = new ObjectMapper();
					ObjectNode root = (ObjectNode) mapper.readTree(data);

					List<String> keysToRemove = new ArrayList<>();
					root.fieldNames().forEachRemaining(field -> {
						boolean startsWithChar = field.startsWith("char");
						JsonNode value = root.get(field);
						String profession = value != null && value.has("profession") ? value.get("profession").asText("") : "";
						String subProfessionId = value != null && value.has("subProfessionId") ? value.get("subProfessionId").asText("") : "";
                        String isNotObtainable =  value != null && value.has("isNotObtainable") ? value.get("isNotObtainable").asText() : "";
                        String rarity = value != null && value.has("rarity") ? value.get("rarity").asText() : "";
						// Remove NPCs/summons
						if (!startsWithChar 
                            || "TOKEN".equalsIgnoreCase(profession)
                            || "notchar1".equalsIgnoreCase(subProfessionId)
                            || "notchar2".equalsIgnoreCase(subProfessionId)
                            || "true".equalsIgnoreCase(isNotObtainable)
                            || "TIER_1".equalsIgnoreCase(rarity)
                            || "TIER_2".equalsIgnoreCase(rarity)
                            || "TIER_3".equalsIgnoreCase(rarity)
                            // || "TIER_4".equalsIgnoreCase(rarity)
                            // || "TIER_5".equalsIgnoreCase(rarity)
                            ) {
							keysToRemove.add(field);
						}
					});

					// Apply removals
					for (String key : keysToRemove) {
						root.remove(key);
                        // System.out.println(key);
					}

					// Keep only selected fields (whitelist) in each remaining character
					List<String> fieldsToKeep = Arrays.asList(
						"name",
                        "skills",
                        "rarity",
                        "profession"
					);
                    List<String> skillFieldsKeep = Arrays.asList(
                        "skillId"
					);

					root.fieldNames().forEachRemaining(field -> {
						JsonNode node = root.get(field);
						if (node instanceof ObjectNode) {
							ObjectNode charObj = (ObjectNode) node;
							charObj.retain(fieldsToKeep);

							// If skills exists and is an array, retain only specified fields within each skill object
							JsonNode skillsNode = charObj.get("skills");
							if (skillsNode instanceof ArrayNode) {
								ArrayNode skillsArray = (ArrayNode) skillsNode;
								for (int i = 0; i < skillsArray.size(); i++) {
									JsonNode skill = skillsArray.get(i);
									if (skill instanceof ObjectNode) {
										((ObjectNode) skill).retain(skillFieldsKeep);
									}
								}
							}
						}
					});

                    // System.out.println(root);
                    // System.out.println(root.toPrettyString());
                    // System.out.println("Filtered entries remaining: " + root.size());
                    // Map<String, Character> mapped = new ObjectMapper().convertValue(
                    //     root,
                    //     new TypeReference<Map<String, Character>>() {}
                    // );
                    return root;
            
            } catch (IOException | InterruptedException e) {
                    System.err.println("Error fetching data: " + e.getMessage());
                    e.printStackTrace();
                    System.out.println("Error");
                    return null;
            }
    }
}
