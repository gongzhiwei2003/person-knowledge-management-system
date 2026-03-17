package com.learn.knowledgesystem.dto;

import lombok.Data;
import java.util.List;

@Data
public class AiRoadmapDTO {
    private List<Node> nodes;

    @Data
    public static class Node {
        private String title;
        private String description;
        private List<Resource> resources;
    }

    @Data
    public static class Resource {
        private String type;  // article, video, course, doc
        private String title;
        private String url;
    }

}