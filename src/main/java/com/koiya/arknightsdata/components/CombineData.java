package com.koiya.arknightsdata.components;

import org.springframework.stereotype.Service;
import com.koiya.arknightsdata.entities.Character;
import com.koiya.arknightsdata.entities.MasteryLevel;
import com.koiya.arknightsdata.entities.Skill;
import com.koiya.arknightsdata.entities.CharacterData;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;


@Service
public class CombineData {

    private final FetchSheets fetchSheets;

    public CombineData(FetchSheets fetchSheets) {
        this.fetchSheets = fetchSheets;
        
    }

    public static void main(String[] args) {
        // System.out.println("Combine Data Component");
        // System.out.println(fetchAndCombineData());
    }

    public Map<String, Character> fetchAndCombineData() {
        FetchOperatorData fetchOperatorData = new FetchOperatorData();
        // FetchSheets fetchSheets = new FetchSheets();

        CompletableFuture<JsonNode> operatorFuture = CompletableFuture.supplyAsync(() -> {
            System.out.println("Fetching Operator Data...");
            return fetchOperatorData.fetchOperatorList();
        });

        CompletableFuture<ArrayNode> sheetsFuture = CompletableFuture.supplyAsync(() -> {
            System.out.println("Fetching Mastery Data...");
            return fetchSheets.parseOperatorsData();
        });

        CompletableFuture.allOf(operatorFuture, sheetsFuture).join();
        ArrayNode sheetsObj = sheetsFuture.join();
        JsonNode operators = operatorFuture.join();

        Set<String> matchedNames = new HashSet<>();
        Set<String> unmatchedNames = new HashSet<>();
        for (JsonNode node : sheetsObj) {
            // System.out.println(node.get("name").asText());
            unmatchedNames.add(node.get("name").asText());
        }
        Map<String, Character> charMap = new HashMap<>();

        for (Map.Entry<String, JsonNode> entry : operators.properties()) {
            JsonNode operatorData = entry.getValue();
            String operatorName = operatorData.get("name").asText();
            for (JsonNode sheetData : sheetsObj) {
            // System.out.println(node.get("name").asText());
                if (sheetData.get("name").asText().equalsIgnoreCase(operatorName)) {
                    // System.out.println("ID of op: " + entry.getKey());
                    String opId = entry.getKey();
                    // System.out.println("Direct Match Found: " + operatorName + " <=> " + sheetData.get("name").asText());
                    matchedNames.add(sheetData.get("name").asText());
                    String opName = operatorData.get("name").asText();
                    String summary = sheetData.get("summary").asText();
                    String rarity = operatorData.get("rarity").asText();
                    String profession = operatorData.get("profession").asText();
                    // System.out.println("Name: " + opName);
                    // System.out.println("Summary: " + summary);
                    // System.out.println("Rarity: " + rarity);
                    // System.out.println("Profession: " + profession);

                    List<Skill> updatedSkills = getSkills(sheetData.get("skills"), operatorData.get("skills"));
                    // System.out.println("Updated skills: " + updatedSkills);
                    // System.out.println(operatorData.get("skills").toPrettyString());
                    // System.out.println(sheetData.get("skills").toPrettyString());
                    Character character = new Character(
                        opName,
                        updatedSkills,
                        rarity,
                        profession,
                        summary
                    );
                    charMap.put(opId, character);
                }
            }
            
        }
        //Sort the final map by id
        Map<String, Character> finalCharMap = sortMap(charMap);
        unmatchedNames.removeAll(matchedNames);
        // System.out.println("Size of operators: " + operators.size());
        // System.out.println("Size of sheet: " + sheetsObj.size() + "\nMatches Found: " + matchedNames.size());
        // System.out.println("Unmatched Operators:" + unmatchedNames);

        try {
            return finalCharMap;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Map<String, Character> sortMap(Map<String, Character> unsortedMap) {
        Map<String, Character> sortedMap = unsortedMap.entrySet()
            .stream()
            .sorted((e1, e2) -> {
                int num1 = Integer.parseInt(e1.getKey().replaceAll("\\D+", ""));
                int num2 = Integer.parseInt(e2.getKey().replaceAll("\\D+", ""));
                return Integer.compare(num1, num2);
            })
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                Map.Entry::getValue,
                (e1, e2) -> e1,
                LinkedHashMap::new
            ));
        return sortedMap;
    }

    private List<Skill> getSkills(JsonNode sheetSkillsOperator, JsonNode operatorSkills) {
        List<Skill> resuSkills = new ArrayList<>(3);
        for(JsonNode opSkillNode : operatorSkills){
            String skillId = opSkillNode.get("skillId").asText();
            resuSkills.add(new Skill(skillId, new ArrayList<>()));
        }

        for(JsonNode skillNode : sheetSkillsOperator){
            // System.out.println(" Skill Name: " + skillNode);
            String skillField = skillNode.fieldNames().next();
            // System.out.println(" Skill Name: " + skillNode.fieldNames().next());
            Pattern pattern = Pattern.compile("S(\\d+)M(\\d+)");
            Matcher matcher = pattern.matcher(skillField);
                        
            if (matcher.find()) {
                int skillNum = Integer.parseInt(matcher.group(1));
                int masteryLevel = Integer.parseInt(matcher.group(2));
                JsonNode gradesBefore = skillNode.get(skillField);
                ArrayList<String> gradesAfter = new ArrayList<>();
                
                if (gradesBefore.isArray()) {
                    gradesBefore.forEach(element -> gradesAfter.add(element.asText()));
                }

                int operatorSkillIndex = skillNum - 1;
                String skillId = operatorSkills.get(operatorSkillIndex).get("skillId").asText();
                
                // System.out.println(" Skill Number: " + skillNum + ", Mastery Level: " + masteryLevel + ", Skill ID: " + skillId + ", Grades: " + gradesAfter);
                resuSkills = resuSkills.stream()
                    .map(skill -> {
                    if (skill.skillId().equals(skillId)) {
                        List<MasteryLevel> ranks = skill.skillRanks();
                        
                        MasteryLevel masteryLevelObj = new MasteryLevel("M" + masteryLevel, gradesAfter);
                        
                        // Check if skillRanks is null
                        if (ranks == null) {
                            // Create new list with the mastery level
                            return new Skill(skill.skillId(), List.of(masteryLevelObj));
                        } else {
                            // Add to existing list
                            List<MasteryLevel> updatedRanks = new ArrayList<>(ranks);
                            updatedRanks.add(masteryLevelObj);
                            return new Skill(skill.skillId(), updatedRanks);
                        }
                    }
                    return skill;
                })
                .toList();
            }
        }
        return resuSkills;
    }
}
