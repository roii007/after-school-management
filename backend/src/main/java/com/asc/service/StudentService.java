package com.asc.service;

import com.asc.common.BizException;
import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.dto.TransferDTO;
import com.asc.entity.CourseClass;
import com.asc.entity.PointAccount;
import com.asc.entity.School;
import com.asc.entity.SchoolClass;
import com.asc.entity.Student;
import com.asc.entity.SysUser;
import com.asc.mapper.CourseClassMapper;
import com.asc.mapper.PointAccountMapper;
import com.asc.mapper.SchoolClassMapper;
import com.asc.mapper.SchoolMapper;
import com.asc.mapper.StudentMapper;
import com.asc.mapper.SysUserMapper;
import com.asc.security.UserContext;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentMapper studentMapper;
    private final SchoolClassMapper classMapper;
    private final SchoolMapper schoolMapper;
    private final PointAccountMapper pointAccountMapper;
    private final CourseClassMapper courseClassMapper;
    private final SysUserMapper userMapper;

    public PageResult<Map<String, Object>> pageStudents(PageQuery query) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<Student>()
                .eq(query.getClassId() != null, Student::getClassId, query.getClassId())
                .eq(query.getStatus() != null, Student::getStatus, query.getStatus())
                .and(StringUtils.hasText(query.getKeyword()), w -> w
                        .like(Student::getStudentName, query.getKeyword())
                        .or().like(Student::getStudentNo, query.getKeyword())
                        .or().like(Student::getGuardian, query.getKeyword()))
                .orderByDesc(Student::getId);
        if (Objects.equals(UserContext.require().getDataScope(), 3)) {
            List<Long> classIds = courseClassMapper.selectList(new LambdaQueryWrapper<CourseClass>()
                            .eq(CourseClass::getTeacherId, UserContext.userId())).stream()
                    .map(CourseClass::getClassId).distinct().collect(java.util.stream.Collectors.toList());
            if (classIds.isEmpty()) {
                wrapper.eq(Student::getId, -1L);
            } else {
                wrapper.in(Student::getClassId, classIds);
            }
        }
        Page<Student> page = studentMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        Map<Long, SchoolClass> classes = classMap();
        List<Map<String, Object>> records = new ArrayList<>();
        for (Student student : page.getRecords()) {
            records.add(toMap(student, classes.get(student.getClassId())));
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public Map<String, Object> getStudent(Long id) {
        Student student = studentMapper.selectById(id);
        if (student == null) {
            throw new BizException("学生不存在");
        }
        Map<String, Object> map = toMap(student, classMapper.selectById(student.getClassId()));
        PointAccount account = pointAccountMapper.selectOne(
                new LambdaQueryWrapper<PointAccount>().eq(PointAccount::getStudentId, id));
        map.put("pointAccount", account);
        return map;
    }

    public Student createStudent(Student student) {
        if (!StringUtils.hasText(student.getStudentNo())) {
            throw new BizException("学号不能为空");
        }
        Long exists = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, student.getStudentNo()));
        if (exists != null && exists > 0) {
            throw new BizException("学号已存在：" + student.getStudentNo());
        }
        SchoolClass schoolClass = requireClass(student.getClassId());
        student.setId(null);
        student.setSchoolId(schoolClass.getSchoolId());
        if (!StringUtils.hasText(student.getGender())) {
            student.setGender("男");
        }
        student.setBindStatus(0);
        student.setPoints(0);
        student.setStatus(student.getStatus() == null ? 1 : student.getStatus());
        studentMapper.insert(student);
        syncClassCount(student.getClassId());

        PointAccount account = new PointAccount();
        account.setStudentId(student.getId());
        account.setBalance(0);
        account.setTotalGain(0);
        account.setTotalUse(0);
        pointAccountMapper.insert(account);
        return student;
    }

    public void updateStudent(Student student) {
        Student old = studentMapper.selectById(student.getId());
        if (old == null) {
            throw new BizException("学生不存在");
        }
        if (student.getClassId() != null && !Objects.equals(student.getClassId(), old.getClassId())) {
            SchoolClass target = requireClass(student.getClassId());
            student.setSchoolId(target.getSchoolId());
        }
        studentMapper.updateById(student);
        if (student.getClassId() != null && !Objects.equals(student.getClassId(), old.getClassId())) {
            syncClassCount(old.getClassId());
            syncClassCount(student.getClassId());
        }
    }

    public void deleteStudent(Long id) {
        Student student = studentMapper.selectById(id);
        if (student == null) {
            return;
        }
        studentMapper.deleteById(id);
        syncClassCount(student.getClassId());
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> transfer(TransferDTO dto) {
        Student student = studentMapper.selectById(dto.getStudentId());
        if (student == null) {
            throw new BizException("学生不存在");
        }
        SchoolClass target = requireClass(dto.getClassId());
        if (Objects.equals(student.getClassId(), dto.getClassId())) {
            throw new BizException("学生已在目标班级");
        }
        Long oldClassId = student.getClassId();
        Student update = new Student();
        update.setId(student.getId());
        update.setClassId(target.getId());
        update.setSchoolId(target.getSchoolId());
        studentMapper.updateById(update);
        syncClassCount(oldClassId);
        syncClassCount(target.getId());

        Map<String, Object> result = new HashMap<>();
        result.put("studentId", student.getId());
        result.put("oldClassId", oldClassId);
        result.put("newClassId", target.getId());
        result.put("reason", dto.getReason());
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择 Excel 文件");
        }
        int success = 0;
        List<String> errors = new ArrayList<>();
        try (InputStream in = file.getInputStream(); Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                String studentNo = formatter.formatCellValue(row.getCell(0)).trim();
                String name = formatter.formatCellValue(row.getCell(1)).trim();
                if (studentNo.isEmpty() && name.isEmpty()) {
                    continue;
                }
                try {
                    if (studentNo.isEmpty() || name.isEmpty()) {
                        throw new BizException("学号或姓名为空");
                    }
                    String gender = formatter.formatCellValue(row.getCell(2)).trim();
                    String className = formatter.formatCellValue(row.getCell(3)).trim();
                    SchoolClass schoolClass = classMapper.selectOne(new LambdaQueryWrapper<SchoolClass>()
                            .eq(SchoolClass::getClassName, className).last("limit 1"));
                    if (schoolClass == null) {
                        throw new BizException("班级不存在：" + className);
                    }
                    Student student = new Student();
                    student.setStudentNo(studentNo);
                    student.setStudentName(name);
                    student.setGender(gender.isEmpty() ? "男" : gender);
                    student.setClassId(schoolClass.getId());
                    Cell guardianCell = row.getCell(4);
                    Cell phoneCell = row.getCell(5);
                    student.setGuardian(guardianCell == null ? null : formatter.formatCellValue(guardianCell));
                    student.setGuardianPhone(phoneCell == null ? null : formatter.formatCellValue(phoneCell));
                    createStudent(student);
                    success++;
                } catch (Exception e) {
                    errors.add("第 " + (i + 1) + " 行：" + e.getMessage());
                }
            }
        } catch (Exception e) {
            throw new BizException("Excel 解析失败：" + e.getMessage());
        }
        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        result.put("failed", errors.size());
        result.put("errors", errors);
        return result;
    }

    public byte[] exportCsv(Long classId) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<Student>()
                .eq(classId != null, Student::getClassId, classId).orderByAsc(Student::getStudentNo);
        List<Student> students = studentMapper.selectList(wrapper);
        Map<Long, SchoolClass> classes = classMap();
        StringBuilder sb = new StringBuilder("\uFEFF学号,姓名,性别,班级,监护人,监护人手机号,绑定状态,积分\n");
        for (Student s : students) {
            SchoolClass c = classes.get(s.getClassId());
            sb.append(s.getStudentNo()).append(',')
                    .append(s.getStudentName()).append(',')
                    .append(s.getGender()).append(',')
                    .append(c == null ? "" : c.getClassName()).append(',')
                    .append(s.getGuardian() == null ? "" : s.getGuardian()).append(',')
                    .append(s.getGuardianPhone() == null ? "" : s.getGuardianPhone()).append(',')
                    .append(Objects.equals(s.getBindStatus(), 1) ? "已绑定" : "未绑定").append(',')
                    .append(s.getPoints()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public PageResult<Map<String, Object>> pageClasses(PageQuery query) {
        LambdaQueryWrapper<SchoolClass> wrapper = new LambdaQueryWrapper<SchoolClass>()
                .and(StringUtils.hasText(query.getKeyword()), w -> w
                        .like(SchoolClass::getClassName, query.getKeyword())
                        .or().like(SchoolClass::getGrade, query.getKeyword()))
                .eq(query.getSchoolId() != null, SchoolClass::getSchoolId, query.getSchoolId())
                .orderByAsc(SchoolClass::getId);
        Page<SchoolClass> page = classMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (SchoolClass c : page.getRecords()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", c.getId());
            map.put("schoolId", c.getSchoolId());
            School school = c.getSchoolId() == null ? null : schoolMapper.selectById(c.getSchoolId());
            map.put("schoolName", school == null ? null : school.getSchoolName());
            map.put("grade", c.getGrade());
            map.put("className", c.getClassName());
            map.put("headTeacherId", c.getHeadTeacherId());
            SysUser headTeacher = c.getHeadTeacherId() == null ? null : userMapper.selectById(c.getHeadTeacherId());
            map.put("headTeacherName", headTeacher == null ? null : headTeacher.getRealName());
            map.put("room", c.getRoom());
            Long count = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                    .eq(Student::getClassId, c.getId()));
            map.put("studentCount", count);
            Long courseCount = courseClassMapper.selectCount(new LambdaQueryWrapper<CourseClass>()
                    .eq(CourseClass::getClassId, c.getId()));
            map.put("courseCount", courseCount == null ? 0 : courseCount);
            map.put("status", c.getStatus());
            records.add(map);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public List<SchoolClass> listClasses() {
        return classMapper.selectList(new LambdaQueryWrapper<SchoolClass>().orderByAsc(SchoolClass::getId));
    }

    public SchoolClass createClass(SchoolClass schoolClass) {
        if (!StringUtils.hasText(schoolClass.getClassName())) {
            throw new BizException("班级名称不能为空");
        }
        schoolClass.setId(null);
        schoolClass.setStudentCount(0);
        schoolClass.setStatus(schoolClass.getStatus() == null ? 1 : schoolClass.getStatus());
        classMapper.insert(schoolClass);
        return schoolClass;
    }

    public void updateClass(SchoolClass schoolClass) {
        classMapper.updateById(schoolClass);
    }

    public void deleteClass(Long id) {
        Long count = studentMapper.selectCount(new LambdaQueryWrapper<Student>().eq(Student::getClassId, id));
        if (count != null && count > 0) {
            throw new BizException("班级下仍有学生，无法删除");
        }
        classMapper.deleteById(id);
    }

    public List<School> listSchools() {
        return schoolMapper.selectList(new LambdaQueryWrapper<School>().orderByAsc(School::getId));
    }

    private SchoolClass requireClass(Long classId) {
        if (classId == null) {
            throw new BizException("请选择班级");
        }
        SchoolClass schoolClass = classMapper.selectById(classId);
        if (schoolClass == null) {
            throw new BizException("班级不存在");
        }
        return schoolClass;
    }

    private void syncClassCount(Long classId) {
        if (classId == null) {
            return;
        }
        Long count = studentMapper.selectCount(new LambdaQueryWrapper<Student>().eq(Student::getClassId, classId));
        SchoolClass update = new SchoolClass();
        update.setId(classId);
        update.setStudentCount(count == null ? 0 : count.intValue());
        classMapper.updateById(update);
    }

    private Map<Long, SchoolClass> classMap() {
        Map<Long, SchoolClass> map = new HashMap<>();
        for (SchoolClass c : classMapper.selectList(null)) {
            map.put(c.getId(), c);
        }
        return map;
    }

    private Map<String, Object> toMap(Student s, SchoolClass c) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", s.getId());
        map.put("studentNo", s.getStudentNo());
        map.put("studentName", s.getStudentName());
        map.put("gender", s.getGender());
        map.put("classId", s.getClassId());
        map.put("className", c == null ? null : c.getClassName());
        map.put("grade", c == null ? null : c.getGrade());
        map.put("schoolId", s.getSchoolId());
        School school = s.getSchoolId() == null ? null : schoolMapper.selectById(s.getSchoolId());
        map.put("schoolName", school == null ? null : school.getSchoolName());
        map.put("guardian", s.getGuardian());
        map.put("guardianPhone", s.getGuardianPhone());
        map.put("bindStatus", s.getBindStatus());
        map.put("points", s.getPoints());
        map.put("status", s.getStatus());
        map.put("createTime", s.getCreateTime());
        return map;
    }
}
