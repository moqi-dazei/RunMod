package com.moqi.runmod.api;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

public class RunRecord {
    public String theModId;
    public int thePageIndex;
    public List<ResourceLocation> theFolderPath;

    public RunRecord(String theModId,int thePageIndex,List<ResourceLocation> theFolderPath){
        this.theModId = theModId;
        this.thePageIndex = thePageIndex;
        this.theFolderPath = theFolderPath;
    }
}
