package com.koiya.arknightsdata.components;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.hibernate.annotations.Comment;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;

import java.io.IOException;
import java.security.GeneralSecurityException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.model.ValueRange;

import jakarta.annotation.PostConstruct;

import com.google.api.services.sheets.v4.model.BatchGetValuesResponse;
import org.springframework.stereotype.Component;

@Component
public class FetchSheets {

    @Autowired
    private Environment env;

    public FetchSheets(Environment env){
        this.env = env;
    }

    public static void main(String[] args) {
        // FetchSheets fetchSheets = new FetchSheets();
        // fetchSheets.parseOperatorsDataTest();
        // System.out.println(fetchSheets.parseOperatorsData().toPrettyString());
        // System.out.println("API: " + fetchSheets.getApiKey());
        // System.out.println(getApiKey());
    }



    public List<ValueRange> getSheetsData() {
        String spreadsheetId = "1iJF12O6QOba1dlUVmobwvc1eBZE7FRB6-tKxmZEcG1I";
        String apiKey = env.getProperty("GOOGLE_API_KEY");
        List<String> ranges = Arrays.asList(
                "Vanguards!A4:J",
                "Guards!A4:J",
                "Defenders!A4:J",
                "Snipers!A4:J",
                "Casters!A4:J",
                "Medics!A4:J",
                "Specialists!A4:J",
                "Supporters!A4:J");

        try {
            Sheets service = new Sheets.Builder(
                    GoogleNetHttpTransport.newTrustedTransport(),
                    GsonFactory.getDefaultInstance(),
                    null)
                    .setApplicationName("arknights")
                    .build();

            BatchGetValuesResponse batchResponse = service.spreadsheets().values()
                    .batchGet(spreadsheetId)
                    .setRanges(ranges)
                    .setKey(apiKey)
                    .execute();

            List<ValueRange> valueRanges = batchResponse.getValueRanges();

            return valueRanges;
        } catch (IOException | GeneralSecurityException e) {
            e.printStackTrace();
            return null;
        }
    }

    private void parseOperatorsDataTest() {
        List<ValueRange> data = getSheetsData();
        Pattern pattern = Pattern.compile("S(\\d+)M(\\d+)");
        List<Object> prevRow = new ArrayList<>();
        for (ValueRange valueRange : data) {
            List<List<Object>> rows = valueRange.getValues();
            if (rows != null) {

                for (List<Object> row : rows) {
                    if (row == null || row.isEmpty()) {
                        continue;
                    }
                    if (row.size() == 10 && row.get(row.size() - 1).toString().contains("Last Updated")) {
                        System.out.println("New Operator");
                        continue;
                    }
                    String value = row.toString().trim();

                    if (prevRow != null && !prevRow.isEmpty()
                            && pattern.matcher(prevRow.get(0).toString().trim()).find()) {
                        // System.out.println(row.size() < 9 ? "empty" : row.get(0).toString().trim());
                        if (!value.contains("Last Updated") && row.size() < 9 && !pattern.matcher(value).find()) {
                            System.out.println("Matched Prev:" + prevRow + " Curr:" + value + "Row Size: " + row.size());
                        }
                    } else if (skipRows(row)) {
                        continue;
                    }
                    // System.out.println("Curr: " + row);
                    // System.out.println("Prev: " + prevRow);

                    // System.out.println(row.size());

                    prevRow = row;
                }
            }
        }
    }

    public ArrayNode parseOperatorsData() {
        // Values to exclude
        // Set<String> excludedValues = new HashSet<>(Arrays.asList(
        // "Vanguards", "Unit", "Skill", "Story", "Advanced"));

        List<ValueRange> data = getSheetsData();

        ObjectMapper mapper = new ObjectMapper();
        ArrayNode charList = mapper.createArrayNode();
        String currName = null;
        String currSummary = "";
        ObjectNode currChar = null;
        List<Object> prevRow = new ArrayList<>();
        String skillName = null;
        ArrayNode skills = null;
        ObjectNode skillsNode = null;
        ArrayNode ranksNode = null;
        Pattern skillPattern = Pattern.compile("S(\\d+)M(\\d+)");
        List<Object> extraSkill = null;

        List<String> extraAddedList = new ArrayList<>();

        for (ValueRange valueRange : data) {
            List<List<Object>> rows = valueRange.getValues();
            if (rows != null) {
                for (List<Object> row : rows) {
                    if (
                        row == null || row.isEmpty()
                        || (row.size() == 10 && row.get(row.size() - 1).toString().contains("Last Updated"))) {
                        // Empty row resets the current operator
                        // System.out.println("Empty row encountered. Resetting current operator. :" +
                        // row);
                        if (currName != null) {
                            charList.add(currChar);
                        }
                        currName = null;
                        continue;
                    }

                    // Skip rows
                    String value = row.toString().trim();
                    // if (prevRow != null && !prevRow.isEmpty()
                    //         && skillPattern.matcher(prevRow.get(0).toString().trim()).find()) {
                    //     System.out.println("Prev:" + prevRow + " Curr:" + value + "Row Size: " + row.size());
                    //     if (!value.contains("Last Updated") && row.size() == 6 && !skillPattern.matcher(value).find()) {
                    //         System.out.println("Matched");
                    //         extraSkill = row;
                    //         // extraAddedList.add(row.toString());
                    //     }
                    // } else 
                    if (skipRows(row)) {
                        // System.out.println("Skipping Row: " + row);
                        continue;
                    }
                    // ADDING OPERATORS START HERE
                    // System.out.println("Row Process: " + row);
                    // System.out.println("Size: " + row.size());
                    // Get first element (operator name or empty)
                    Object firstElement = row.get(0);

                    String name = (firstElement != null && !firstElement.toString().trim().isEmpty())
                            ? firstElement.toString().trim()
                            : null;
                    // If name is not empty, it's a new operator
                    if (name != null && !name.isEmpty() && currName == null) {
                        // System.out.println("Adding new operator: " + name);
                        // charList.add(currChar);
                        // System.out.println("New Operator Found: " + name);
                        currChar = mapper.createObjectNode();
                        currName = name;
                        currChar.put("name", currName);

                        String para = row.get(row.size() - 1).toString().trim();
                        currSummary = para;
                        currChar.put("summary", currSummary);
                        skills = currChar.has("skills") ? (ArrayNode) currChar.get("skills")
                        : mapper.createArrayNode();
                        continue;
                    }
                    if (currName != null && currChar != null) {
                        if(extraSkill != null){
                            System.out.println(" Extra Skill Row Detected: " + extraSkill);
                            System.out.println(" Merging Extra Skill Data for Skill " + skillName + ": " + ranksNode);
                                // Append extra skill ranks
                                for (int i = 2; i < 8 && i < extraSkill.size(); i++) {
                                    Object rankObj = extraSkill.get(i);
                                    if (rankObj != null) {
                                        String rank = rankObj.toString().trim();
                                        if (!rank.isEmpty()) {
                                            ranksNode.add(rank);
                                        }
                                    }
                                }
                            skillsNode.set(skillName, ranksNode);
                            extraSkill = null; // Reset after use
                            
                        } 
                        else if (skillPattern.matcher(row.get(0).toString().trim()).find()) {
                            skillName = row.get(0).toString().trim();
                            System.out.println("Skill: " + skillName);

                            System.out.println(" Skill for " + currName + ": " + skillName);
                            if (skillName != null && !skillName.isEmpty()) {
                                ranksNode = mapper.createArrayNode();
                                skillsNode = mapper.createObjectNode();
                                // Get ranks
                                for (int i = 2; i < 8 && i < row.size(); i++) {
                                    Object rankObj = row.get(i);
                                    if (rankObj != null) {
                                        String rank = rankObj.toString().trim();
                                        if (!rank.isEmpty()) {
                                            ranksNode.add(rank);
                                        }
                                    }
                                }
                                skillsNode.set(skillName, ranksNode);
                                skills.add(skillsNode);
                            }
                        }
                        currChar.set("skills", skills);
                        // System.out.println(skills.toString());
                    }
                    prevRow = row;
                    // System.out.println(row.size());
                    System.out.println(currChar.toPrettyString());
                }

            }

        }
        if (currName != null) {
            charList.add(currChar);
        }
        System.out.println("Extra Skills Added: " + extraAddedList);
        return charList;

    }

    private Boolean skipRows(List<Object> row) {
        String[] excludeArray = {
                "Skill", };
        String regex = ".*(?:" + String.join("|", excludeArray) + ").*";
        String value = row.toString().trim();
        if (row.size() <= 1
                || row.size() == 4
                || row.get(0).toString().trim().isEmpty()
                || value.matches(regex)) {
            // System.out.println("Row skipped: " + value);
            return true;
        }
        return false;
    }
}
