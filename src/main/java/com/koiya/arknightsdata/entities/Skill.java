package com.koiya.arknightsdata.entities;
import java.util.List;

public record Skill(
    String skillId,
    List<MasteryLevel> skillRanks
) {}



/* 
 *   "char_2025_shu": {
    "name": "Shu",
    "description": "Can heal allies by using skill(s)",
    "skills": [
      {
        "skillId": "skchr_shu_1",
        "skillRanks": null
      },
      {
        "skillId": "skchr_shu_2",
        "skillRanks": null
      },
      {
        "skillId": "skchr_shu_3",
        "skillRanks": [
            {
                level: "M2"
                grades: [A, A, A],
            },
            {
                M3: [S, A, *],
            },
        ]
      }
    ],
    "rarity": "TIER_6",
    "profession": "TANK",
    "summary": null
  },
 * 
*/

