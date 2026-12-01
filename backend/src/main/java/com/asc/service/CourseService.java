package com.asc.service;

import com.asc.common.BizException;
import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.dto.UserSaveDTO;
import com.asc.entity.Course;
import com.asc.entity.CourseClass;
import com.asc.entity.Lesson;
import com.asc.entity.SchoolClass;
import com.asc.entity.Student;
import com.asc.entity.StudentCourse;
import com.asc.entity.SysRole;
import com.asc.entity.SysUser;
import com.asc.entity.SysUserRole;
import com.asc.entity.Work;
import com.asc.mapper.CourseClassMapper;
import com.asc.mapper.CourseMapper;
import com.asc.mapper.LessonMapper;
import com.asc.mapper.SchoolClassMapper;
import com.asc.mapper.StudentCourseMapper;
import com.asc.mapper.StudentMapper;
import com.asc.mapper.SysRoleMapper;
import com.asc.mapper.SysUserMapper;
import com.asc.mapper.SysUserRoleMapper;
import com.asc.mapper.WorkMapper;
import com.asc.security.UserContext;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseMapper courseMapper;
    private final CourseClassMapper courseClassMapper;
    private final LessonMapper lessonMapper;
    private final StudentMapper studentMapper;
    private final StudentCourseMapper studentCourseMapper;
    private final SchoolClassMapper classMapper;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final WorkMapper workMapper;
    private final SystemService systemService;

    public PageResult<Map<String, Object>> pageCourses(PageQuery query, String category, Long teacherId) {
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<Course>()
                .like(StringUtils.hasText(query.getKeyword()), Course::getCourseName, query.getKeyword())
                .eq(StringUtils.hasText(category), Course::getCategory, category)
                .eq(teacherId != null, Course::getTeacherId, teacherId)
                .eq(query.getStatus() != null, Course::getStatus, query.getStatus())
                .orderByDesc(Course::getId);
        if (Objects.equals(UserContext.require().getDataScope(), 3)) {
            Long uid = UserContext.userId();
            List<Long> courseIds = courseClassMapper.selectList(new LambdaQueryWrapper<CourseClass>()
                            .eq(CourseClass::getTeacherId, uid)).stream()
                    .map(CourseClass::getCourseId).distinct().collect(Collectors.toList());
            wrapper.and(w -> {
                w.eq(Course::getTeacherId, uid);
                if (!courseIds.isEmpty()) {
                    w.or().in(Course::getId, courseIds);
                }
            });
        }
        Page<Course> page = courseMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (Course course : page.getRecords()) {
            records.add(courseMap(course));
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public Map<String, Object> getCourse(Long id) {
        Course course = courseMapper.selectById(id);
        if (course == null) {
            throw new BizException("课程不存在");
        }
        Map<String, Object> map = courseMap(course);
        map.put("classes", listCourseClasses(id));
        map.put("lessons", listLessons(id, null));
        return map;
    }

    public Course createCourse(Course course) {
        if (!StringUtils.hasText(course.getCourseName())) {
            throw new BizException("课程名称不能为空");
        }
        course.setId(null);
        if (!StringUtils.hasText(course.getCourseCode())) {
            course.setCourseCode("C" + System.currentTimeMillis());
        }
        course.setTotalLesson(course.getTotalLesson() == null ? 16 : course.getTotalLesson());
        course.setStatus(course.getStatus() == null ? 1 : course.getStatus());
        courseMapper.insert(course);
        return course;
    }

    public void updateCourse(Course course) {
        courseMapper.updateById(course);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteCourse(Long id) {
        courseMapper.deleteById(id);
        courseClassMapper.delete(new LambdaQueryWrapper<CourseClass>().eq(CourseClass::getCourseId, id));
        lessonMapper.delete(new LambdaQueryWrapper<Lesson>().eq(Lesson::getCourseId, id));
    }

    public List<Map<String, Object>> listCourseClasses(Long courseId) {
        List<CourseClass> list = courseClassMapper.selectList(new LambdaQueryWrapper<CourseClass>()
                .eq(CourseClass::getCourseId, courseId).orderByAsc(CourseClass::getId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (CourseClass cc : list) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", cc.getId());
            map.put("courseId", cc.getCourseId());
            map.put("classId", cc.getClassId());
            SchoolClass schoolClass = classMapper.selectById(cc.getClassId());
            map.put("className", schoolClass == null ? null : schoolClass.getClassName());
            map.put("grade", schoolClass == null ? null : schoolClass.getGrade());
            map.put("teacherId", cc.getTeacherId());
            SysUser teacher = userMapper.selectById(cc.getTeacherId());
            map.put("teacherName", teacher == null ? null : teacher.getRealName());
            map.put("lessonTotal", cc.getLessonTotal());
            map.put("finished", cc.getFinished());
            map.put("weekday", cc.getWeekday());
            map.put("timeRange", cc.getTimeRange());
            map.put("startDate", cc.getStartDate());
            map.put("endDate", cc.getEndDate());
            map.put("status", cc.getStatus());
            result.add(map);
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public CourseClass bindClass(Long courseId, CourseClass body) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new BizException("课程不存在");
        }
        if (body.getClassId() == null) {
            throw new BizException("请选择班级");
        }
        Long exists = courseClassMapper.selectCount(new LambdaQueryWrapper<CourseClass>()
                .eq(CourseClass::getCourseId, courseId)
                .eq(CourseClass::getClassId, body.getClassId()));
        if (exists != null && exists > 0) {
            throw new BizException("该班级已绑定此课程");
        }
        body.setId(null);
        body.setCourseId(courseId);
        body.setTeacherId(body.getTeacherId() == null ? course.getTeacherId() : body.getTeacherId());
        body.setLessonTotal(body.getLessonTotal() == null ? course.getTotalLesson() : body.getLessonTotal());
        body.setFinished(0);
        body.setStatus(1);
        body.setStartDate(body.getStartDate() == null ? LocalDate.now() : body.getStartDate());
        courseClassMapper.insert(body);

        List<Student> students = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                .eq(Student::getClassId, body.getClassId()));
        for (Student student : students) {
            Long count = studentCourseMapper.selectCount(new LambdaQueryWrapper<StudentCourse>()
                    .eq(StudentCourse::getStudentId, student.getId())
                    .eq(StudentCourse::getCourseId, courseId));
            if (count == null || count == 0) {
                StudentCourse sc = new StudentCourse();
                sc.setStudentId(student.getId());
                sc.setCourseId(courseId);
                sc.setClassId(body.getClassId());
                studentCourseMapper.insert(sc);
            }
        }
        return body;
    }

    public void unbindClass(Long courseClassId) {
        CourseClass cc = courseClassMapper.selectById(courseClassId);
        if (cc == null) {
            return;
        }
        courseClassMapper.deleteById(courseClassId);
        lessonMapper.delete(new LambdaQueryWrapper<Lesson>()
                .eq(Lesson::getCourseId, cc.getCourseId())
                .eq(Lesson::getClassId, cc.getClassId()));
    }

    public List<Map<String, Object>> listLessons(Long courseId, Long classId) {
        List<Lesson> lessons = lessonMapper.selectList(new LambdaQueryWrapper<Lesson>()
                .eq(courseId != null, Lesson::getCourseId, courseId)
                .eq(classId != null, Lesson::getClassId, classId)
                .orderByAsc(Lesson::getCourseId, Lesson::getLessonNo));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Lesson lesson : lessons) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", lesson.getId());
            map.put("courseId", lesson.getCourseId());
            map.put("classId", lesson.getClassId());
            Course course = lesson.getCourseId() == null ? null : courseMapper.selectById(lesson.getCourseId());
            map.put("courseName", course == null ? null : course.getCourseName());
            SchoolClass clazz = lesson.getClassId() == null ? null : classMapper.selectById(lesson.getClassId());
            map.put("className", clazz == null ? null : clazz.getClassName());
            map.put("lessonNo", lesson.getLessonNo());
            map.put("title", lesson.getTitle());
            map.put("planDate", lesson.getPlanDate());
            map.put("duration", lesson.getDuration());
            map.put("objective", lesson.getObjective());
            map.put("status", lesson.getStatus());
            map.put("createTime", lesson.getCreateTime());
            list.add(map);
        }
        return list;
    }

    public Lesson createLesson(Lesson lesson) {
        lesson.setId(null);
        lesson.setStatus(lesson.getStatus() == null ? 0 : lesson.getStatus());
        lesson.setDuration(lesson.getDuration() == null ? 45 : lesson.getDuration());
        if (lesson.getLessonNo() == null) {
            Long count = lessonMapper.selectCount(new LambdaQueryWrapper<Lesson>()
                    .eq(Lesson::getCourseId, lesson.getCourseId())
                    .eq(Lesson::getClassId, lesson.getClassId()));
            lesson.setLessonNo(count == null ? 1 : count.intValue() + 1);
        }
        lessonMapper.insert(lesson);
        return lesson;
    }

    public void updateLesson(Lesson lesson) {
        lessonMapper.updateById(lesson);
    }

    public void deleteLesson(Long id) {
        lessonMapper.deleteById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public int generateLessons(Long courseId, Long classId) {
        CourseClass cc = courseClassMapper.selectOne(new LambdaQueryWrapper<CourseClass>()
                .eq(CourseClass::getCourseId, courseId)
                .eq(CourseClass::getClassId, classId).last("limit 1"));
        if (cc == null) {
            throw new BizException("请先为课程绑定班级");
        }
        Course course = courseMapper.selectById(courseId);
        int total = cc.getLessonTotal() == null ? 16 : cc.getLessonTotal();
        Long exists = lessonMapper.selectCount(new LambdaQueryWrapper<Lesson>()
                .eq(Lesson::getCourseId, courseId).eq(Lesson::getClassId, classId));
        if (exists != null && exists > 0) {
            throw new BizException("该班级课时计划已生成");
        }
        LocalDate start = cc.getStartDate() == null ? LocalDate.now() : cc.getStartDate();
        for (int i = 1; i <= total; i++) {
            Lesson lesson = new Lesson();
            lesson.setCourseId(courseId);
            lesson.setClassId(classId);
            lesson.setCourseClassId(cc.getId());
            lesson.setLessonNo(i);
            lesson.setTitle("第 " + i + " 课时 · " + (course == null ? "课程教学" : course.getCourseName()));
            lesson.setPlanDate(start.plusWeeks(i - 1L));
            lesson.setDuration(45);
            lesson.setObjective("完成第 " + i + " 课时的教学目标与作品产出");
            lesson.setStatus(0);
            lessonMapper.insert(lesson);
        }
        return total;
    }

    public void finishLesson(Long id) {
        Lesson lesson = lessonMapper.selectById(id);
        if (lesson == null) {
            throw new BizException("课时不存在");
        }
        Lesson update = new Lesson();
        update.setId(id);
        update.setStatus(1);
        lessonMapper.updateById(update);
        if (lesson.getCourseClassId() != null) {
            CourseClass cc = courseClassMapper.selectById(lesson.getCourseClassId());
            if (cc != null) {
                Long finished = lessonMapper.selectCount(new LambdaQueryWrapper<Lesson>()
                        .eq(Lesson::getCourseClassId, cc.getId()).eq(Lesson::getStatus, 1));
                CourseClass ccUpdate = new CourseClass();
                ccUpdate.setId(cc.getId());
                ccUpdate.setFinished(finished == null ? 0 : finished.intValue());
                courseClassMapper.updateById(ccUpdate);
            }
        }
    }

    public PageResult<Map<String, Object>> pageTeachers(PageQuery query) {
        List<Long> teacherRoleIds = roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getRoleCode, "teacher")).stream()
                .map(SysRole::getId).collect(Collectors.toList());
        if (teacherRoleIds.isEmpty()) {
            return PageResult.of(new ArrayList<>(), 0, query.getPage(), query.getSize());
        }
        List<Long> userIds = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                        .in(SysUserRole::getRoleId, teacherRoleIds)).stream()
                .map(SysUserRole::getUserId).distinct().collect(Collectors.toList());
        if (userIds.isEmpty()) {
            return PageResult.of(new ArrayList<>(), 0, query.getPage(), query.getSize());
        }
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .in(SysUser::getId, userIds)
                .and(StringUtils.hasText(query.getKeyword()), w -> w
                        .like(SysUser::getRealName, query.getKeyword())
                        .or().like(SysUser::getPhone, query.getKeyword()))
                .eq(query.getStatus() != null, SysUser::getStatus, query.getStatus())
                .orderByAsc(SysUser::getId);
        if (StringUtils.hasText(query.getSubject())) {
            List<Long> subjectTeacherIds = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                            .eq(Course::getCategory, subjectCode(query.getSubject()))).stream()
                    .map(Course::getTeacherId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
            if (subjectTeacherIds.isEmpty()) {
                wrapper.eq(SysUser::getId, -1L);
            } else {
                wrapper.in(SysUser::getId, subjectTeacherIds);
            }
        }
        Page<SysUser> page = userMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (SysUser user : page.getRecords()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", user.getId());
            map.put("realName", user.getRealName());
            map.put("username", user.getUsername());
            map.put("phone", user.getPhone());
            map.put("avatar", user.getAvatar());
            map.put("status", user.getStatus());
            map.put("name", user.getRealName());
            map.put("gender", "");
            map.put("title", "教师");
            List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                    .eq(Course::getTeacherId, user.getId()));
            map.put("subject", teacherSubject(courses));
            map.put("courseCount", courses.size());
            map.put("courses", courses.stream().map(Course::getCourseName).collect(Collectors.toList()));
            map.put("courseNames", courses.stream().map(Course::getCourseName).collect(Collectors.joining("、")));
            List<CourseClass> classes = courseClassMapper.selectList(new LambdaQueryWrapper<CourseClass>()
                    .eq(CourseClass::getTeacherId, user.getId()));
            map.put("classCount", classes.stream().map(CourseClass::getClassId).distinct().count());
            records.add(map);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public void saveTeacher(Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(String.valueOf(body.get("id")));
        String username = body.get("username") == null ? null : String.valueOf(body.get("username"));
        if (!StringUtils.hasText(username) && id != null) {
            SysUser old = userMapper.selectById(id);
            username = old == null ? null : old.getUsername();
        }
        if (!StringUtils.hasText(username)) {
            username = "teacher" + System.currentTimeMillis();
        }
        UserSaveDTO dto = new UserSaveDTO();
        dto.setId(id);
        dto.setUsername(username);
        dto.setRealName(body.get("name") == null ? null : String.valueOf(body.get("name")));
        dto.setPhone(body.get("phone") == null ? null : String.valueOf(body.get("phone")));
        dto.setStatus(body.get("status") == null ? 1 : Integer.valueOf(String.valueOf(body.get("status"))));
        Long roleId = teacherRoleIds().isEmpty() ? null : teacherRoleIds().get(0);
        dto.setRoleIds(roleId == null ? new ArrayList<>() : Collections.singletonList(roleId));
        systemService.saveUser(dto);
    }

    public void deleteTeacher(Long id) {
        Long courseCount = courseMapper.selectCount(new LambdaQueryWrapper<Course>()
                .eq(Course::getTeacherId, id));
        if (courseCount != null && courseCount > 0) {
            throw new BizException("该教师仍有授课课程，无法删除");
        }
        systemService.deleteUser(id);
    }

    private List<Long> teacherRoleIds() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getRoleCode, "teacher")).stream()
                .map(SysRole::getId).collect(Collectors.toList());
    }

    private String subjectCode(String subject) {
        switch (subject) {
            case "信息技术": return "tech";
            case "美术": return "art";
            case "体育": return "sport";
            case "阅读": return "read";
            default: return subject;
        }
    }

    private String teacherSubject(List<Course> courses) {
        if (courses.isEmpty() || courses.get(0).getCategory() == null) {
            return "";
        }
        switch (courses.get(0).getCategory()) {
            case "tech": return "信息技术";
            case "art": return "美术";
            case "sport": return "体育";
            case "read": return "阅读";
            default: return courses.get(0).getCategory();
        }
    }

    public List<Map<String, Object>> teacherCourses(Long teacherId) {
        List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                .eq(Course::getTeacherId, teacherId).orderByDesc(Course::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Course course : courses) {
            list.add(courseMap(course));
        }
        return list;
    }

    public List<Map<String, Object>> classStudents(Long classId) {
        List<Student> students = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                .eq(Student::getClassId, classId).orderByAsc(Student::getStudentNo));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Student s : students) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", s.getId());
            map.put("studentNo", s.getStudentNo());
            map.put("studentName", s.getStudentName());
            map.put("gender", s.getGender());
            map.put("points", s.getPoints());
            list.add(map);
        }
        return list;
    }

    private Map<String, Object> courseMap(Course course) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", course.getId());
        map.put("courseCode", course.getCourseCode());
        map.put("courseName", course.getCourseName());
        map.put("category", course.getCategory());
        map.put("teacherId", course.getTeacherId());
        SysUser teacher = course.getTeacherId() == null ? null : userMapper.selectById(course.getTeacherId());
        map.put("teacherName", teacher == null ? null : teacher.getRealName());
        map.put("totalLesson", course.getTotalLesson());
        map.put("term", course.getTerm());
        map.put("cover", course.getCover());
        map.put("intro", course.getIntro());
        map.put("status", course.getStatus());
        map.put("createTime", course.getCreateTime());
        List<CourseClass> classes = courseClassMapper.selectList(new LambdaQueryWrapper<CourseClass>()
                .eq(CourseClass::getCourseId, course.getId()));
        map.put("classCount", classes.size());
        map.put("classIds", classes.stream().map(CourseClass::getClassId).collect(Collectors.toList()));
        map.put("classNames", classes.stream().map(cc -> {
            SchoolClass sc = classMapper.selectById(cc.getClassId());
            return sc == null ? null : sc.getClassName();
        }).filter(Objects::nonNull).collect(Collectors.joining("、")));
        map.put("finishedLesson", classes.isEmpty() ? 0 : classes.get(0).getFinished());
        map.put("studentCount", classes.stream().mapToLong(cc -> studentMapper.selectCount(
                new LambdaQueryWrapper<Student>().eq(Student::getClassId, cc.getClassId()))).sum());
        List<Work> works = workMapper.selectList(new LambdaQueryWrapper<Work>()
                .eq(Work::getCourseId, course.getId()));
        map.put("workCount", works.size());
        map.put("approvedCount", works.stream().filter(w -> w.getStatus() != null && w.getStatus() == 1).count());
        return map;
    }
}
