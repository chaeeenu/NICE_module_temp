package com.practice.nice.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NiceAuthResult {

    private String name;
    private String birthDate;
    private String gender;
    private String nationalInfo;
    private String mobileNo;
    private String mobileCo;
    private String di;
    private String ci;
}
