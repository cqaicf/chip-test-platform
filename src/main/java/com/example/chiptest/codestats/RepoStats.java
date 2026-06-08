package com.example.chiptest.codestats;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 单个 GitLab 仓库的统计快照（提交数、新增/删除行、参与人）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RepoStats implements Serializable {

    private String repo;
    private int commits;
    private int additions;
    private int deletions;
    private int authors;
}
