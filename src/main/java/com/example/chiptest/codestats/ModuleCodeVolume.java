package com.example.chiptest.codestats;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 模块维度的代码量（用于看板"各模块今日代码量排行"）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ModuleCodeVolume implements Serializable {

    private String module;
    private int codeVolume;
}
