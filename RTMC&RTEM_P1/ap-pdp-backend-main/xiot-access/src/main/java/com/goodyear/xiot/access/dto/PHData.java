package com.goodyear.xiot.access.dto;
import lombok.Data;

@Data
public class PHData {
    private String equipment;
    private Double water_ph1;
    private Double water_ph2;
    private Double e1HeadPres;

    private Double e2HeadPres;

    private Double e3HeadPres;

    private Double e4HeadPres;


    private Double e1Current;

    private Double e2Current;

    private Double e3Current;

    private Double e4Current;
    private Long Line_in_prod;
    private String pcode;
    private Double prod_speed_takeaway;


    private Double windupoh;
    private Double windupapproach;
    private Double blowoff2;
    private Double cutting;
    private Double decline;
    private Double cooling2;

    private String DateTime;
}
