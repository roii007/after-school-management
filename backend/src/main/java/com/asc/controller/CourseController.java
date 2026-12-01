package com.asc.controller;

import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.common.Result;
import com.asc.entity.Course;
import com.asc.entity.CourseClass;
import com.asc.entity.Lesson;
import com.asc.security.RequirePerm;
import com.asc.service.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    // ---------------- 课程 ----------------

    @GetMapping("/courses")
    @RequirePerm("course:list")
    public Result<PageResult<Map<String, Object>>> courses(PageQuery query,
                                                          @RequestParam(required = false) String category,
                                                          @RequestParam(required = false) Long teacherId) {
        return Result.ok(courseService.pageCourses(query, category, teacherId));
    }

    @GetMapping("/courses/{id}")
    @RequirePerm("course:list")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(courseService.getCourse(id));
    }

    @PostMapping("/courses")
    @RequirePerm("course:list")
    public Result<Course> create(@RequestBody Course course) {
        return Result.ok(courseService.createCourse(course));
    }

    @PutMapping("/courses/{id}")
    @RequirePerm("course:list")
    public Result<Void> update(@PathVariable Long id, @RequestBody Course course) {
        course.setId(id);
        courseService.updateCourse(course);
        return Result.ok();
    }

    @DeleteMapping("/courses/{id}")
    @RequirePerm("course:list")
    public Result<Void> delete(@PathVariable Long id) {
        courseService.deleteCourse(id);
        return Result.ok();
    }

    // ---------------- 课程-班级 ----------------

    @GetMapping("/courses/{id}/classes")
    public Result<List<Map<String, Object>>> courseClasses(@PathVariable Long id) {
        return Result.ok(courseService.listCourseClasses(id));
    }

    @PostMapping("/courses/{id}/classes")
    @RequirePerm("course:list")
    public Result<CourseClass> bindClass(@PathVariable Long id, @RequestBody CourseClass body) {
        return Result.ok(courseService.bindClass(id, body));
    }

    @DeleteMapping("/course-classes/{id}")
    @RequirePerm("course:list")
    public Result<Void> unbindClass(@PathVariable Long id) {
        courseService.unbindClass(id);
        return Result.ok();
    }

    // ---------------- 课时计划 ----------------

    @GetMapping("/lessons")
    @RequirePerm("lesson:list")
    public Result<List<Map<String, Object>>> lessons(@RequestParam(required = false) Long courseId,
                                                     @RequestParam(required = false) Long classId) {
        return Result.ok(courseService.listLessons(courseId, classId));
    }

    @PostMapping("/lessons")
    @RequirePerm("lesson:list")
    public Result<Lesson> createLesson(@RequestBody Lesson lesson) {
        return Result.ok(courseService.createLesson(lesson));
    }

    @PutMapping("/lessons/{id}")
    @RequirePerm("lesson:list")
    public Result<Void> updateLesson(@PathVariable Long id, @RequestBody Lesson lesson) {
        lesson.setId(id);
        courseService.updateLesson(lesson);
        return Result.ok();
    }

    @DeleteMapping("/lessons/{id}")
    @RequirePerm("lesson:list")
    public Result<Void> deleteLesson(@PathVariable Long id) {
        courseService.deleteLesson(id);
        return Result.ok();
    }

    @PostMapping("/lessons/generate")
    @RequirePerm("lesson:list")
    public Result<Map<String, Object>> generate(@RequestBody Map<String, Long> body) {
        int count = courseService.generateLessons(body.get("courseId"), body.get("classId"));
        Map<String, Object> result = new HashMap<>();
        result.put("generated", count);
        return Result.ok(result);
    }

    @PutMapping("/lessons/{id}/finish")
    @RequirePerm("lesson:list")
    public Result<Void> finish(@PathVariable Long id) {
        courseService.finishLesson(id);
        return Result.ok();
    }

    // ---------------- 教师 ----------------

    @GetMapping("/teachers")
    @RequirePerm("teacher:list")
    public Result<PageResult<Map<String, Object>>> teachers(PageQuery query) {
        return Result.ok(courseService.pageTeachers(query));
    }

    @PostMapping("/teachers")
    @RequirePerm("teacher:list")
    public Result<Void> createTeacher(@RequestBody Map<String, Object> body) {
        courseService.saveTeacher(body);
        return Result.ok();
    }

    @PutMapping("/teachers/{id}")
    @RequirePerm("teacher:list")
    public Result<Void> updateTeacher(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        body.put("id", id);
        courseService.saveTeacher(body);
        return Result.ok();
    }

    @DeleteMapping("/teachers/{id}")
    @RequirePerm("teacher:list")
    public Result<Void> deleteTeacher(@PathVariable Long id) {
        courseService.deleteTeacher(id);
        return Result.ok();
    }

    @GetMapping("/teachers/{id}/courses")
    public Result<List<Map<String, Object>>> teacherCourses(@PathVariable Long id) {
        return Result.ok(courseService.teacherCourses(id));
    }
}
