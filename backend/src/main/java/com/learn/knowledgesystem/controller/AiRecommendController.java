package com.learn.knowledgesystem.controller;

import com.learn.knowledgesystem.common.ApiResponse;
import com.learn.knowledgesystem.dto.AiRoadmapDTO;
import com.learn.knowledgesystem.service.AiRecommendService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai-recommend")
public class AiRecommendController {

    @Autowired
    private AiRecommendService aiRecommendService;

    @PostMapping
    public ApiResponse<AiRoadmapDTO> recommend(@RequestBody Map<String, String> request) {
        String goal = request.get("goal");
        if (goal == null || goal.trim().isEmpty()) {
            return ApiResponse.error(400, "学习目标不能为空");
        }
        AiRoadmapDTO roadmap = aiRecommendService.generateRoadmap(goal);
        return ApiResponse.success(roadmap);
    }

}