package com.voiceguard.model;
public record Finding(String ruleId,String category,String severity,String description,String evidence,int utteranceIndex){}