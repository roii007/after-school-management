package com.asc.controller;

import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.common.Result;
import com.asc.entity.School;
import com.asc.entity.SchoolClass;
import com.asc.security.RequirePerm;
import com.asc.service.CourseService;
import com.asc.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ClassController {

    private final StudentService studentService;
    private final CourseService courseService;

    @GetMapping("/classes")
    @RequirePerm("class:list")
    public Result<PageResult<Map<String, Object>>> page(PageQuery query) {
        return Result.ok(studentService.pageClasses(query));
    }

    @GetMapping("/classes/all")
    public Result<List<SchoolClass>> all() {
        return Result.ok(studentService.listClasses());
    }

    @PostMapping("/classes")
    @RequirePerm("class:list")
    public Result<SchoolClass> create(@RequestBody SchoolClass schoolClass) {
        return Result.ok(studentService.createClass(schoolClass));
    }

    @PutMapping("/classes/{id}")
    @RequirePerm("class:list")
    public Result<Void> update(@PathVariable Long id, @RequestBody SchoolClass schoolClass) {
        schoolClass.setId(id);
        studentService.updateClass(schoolClass);
        return Result.ok();
    }

    @DeleteMapping("/classes/{id}")
    @RequirePerm("class:list")
    public Result<Void> delete(@PathVariable Long id) {
        studentService.deleteClass(id);
        return Result.ok();
    }

    @GetMapping("/classes/{id}/students")
    public Result<List<Map<String, Object>>> students(@PathVariable Long id) {
        return Result.ok(courseService.classStudents(id));
    }

    @GetMapping("/schools")
    public Result<List<School>> schools() {
        return Result.ok(studentService.listSchools());
    }
}
