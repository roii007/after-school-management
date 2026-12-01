package com.asc.controller;

import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.common.Result;
import com.asc.dto.TransferDTO;
import com.asc.entity.Student;
import com.asc.security.RequirePerm;
import com.asc.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @GetMapping
    @RequirePerm({"student:list", "teacher:list"})
    public Result<PageResult<Map<String, Object>>> list(PageQuery query) {
        return Result.ok(studentService.pageStudents(query));
    }

    @GetMapping("/{id}")
    @RequirePerm("student:list")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(studentService.getStudent(id));
    }

    @PostMapping
    @RequirePerm("student:list")
    public Result<Student> create(@RequestBody Student student) {
        return Result.ok(studentService.createStudent(student));
    }

    @PutMapping("/{id}")
    @RequirePerm("student:list")
    public Result<Void> update(@PathVariable Long id, @RequestBody Student student) {
        student.setId(id);
        studentService.updateStudent(student);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePerm("student:list")
    public Result<Void> delete(@PathVariable Long id) {
        studentService.deleteStudent(id);
        return Result.ok();
    }

    @PostMapping("/import")
    @RequirePerm("student:import")
    public Result<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file) {
        return Result.ok(studentService.importExcel(file));
    }

    @PostMapping("/transfer")
    @RequirePerm("student:transfer")
    public Result<Map<String, Object>> transfer(@Valid @RequestBody TransferDTO dto) {
        return Result.ok(studentService.transfer(dto));
    }

    @GetMapping("/export")
    @RequirePerm("student:list")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) Long classId) {
        byte[] data = studentService.exportCsv(classId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=students.csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(data);
    }
}
