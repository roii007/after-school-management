package com.asc.service;

import com.asc.entity.Course;
import com.asc.entity.CourseClass;
import com.asc.entity.Lesson;
import com.asc.entity.PointLog;
import com.asc.entity.SchoolClass;
import com.asc.entity.Student;
import com.asc.entity.SysRole;
import com.asc.entity.SysUser;
import com.asc.entity.SysUserRole;
import com.asc.entity.TeacherComment;
import com.asc.entity.Work;
import com.asc.mapper.CourseClassMapper;
import com.asc.mapper.CourseMapper;
import com.asc.mapper.ExchangeOrderMapper;
import com.asc.mapper.LessonMapper;
import com.asc.mapper.PointLogMapper;
import com.asc.mapper.SchoolClassMapper;
import com.asc.mapper.StudentMapper;
import com.asc.mapper.SysRoleMapper;
import com.asc.mapper.SysUserMapper;
import com.asc.mapper.SysUserRoleMapper;
import com.asc.mapper.TeacherCommentMapper;
import com.asc.mapper.WorkMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final StudentMapper studentMapper;
    private final SchoolClassMapper classMapper;
    private final CourseMapper courseMapper;
    private final CourseClassMapper courseClassMapper;
    private final WorkMapper workMapper;
    private final TeacherCommentMapper commentMapper;
    private final PointLogMapper pointLogMapper;
    private final ExchangeOrderMapper orderMapper;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final LessonMapper lessonMapper;

    public Map<String, Object> overview() {
        long studentCount = count(studentMapper.selectCount(null));
        long classCount = count(classMapper.selectCount(null));
        long courseCount = count(courseMapper.selectCount(null));
        long workCount = count(workMapper.selectCount(null));
        long pending = count(workMapper.selectCount(new LambdaQueryWrapper<Work>().eq(Work::getStatus, 0)));
        long approved = count(workMapper.selectCount(new LambdaQueryWrapper<Work>().eq(Work::getStatus, 1)));
        long commentCount = count(commentMapper.selectCount(null));
        long orderCount = count(orderMapper.selectCount(null));
        long rejected = count(workMapper.selectCount(new LambdaQueryWrapper<Work>().eq(Work::getStatus, 2)));

        List<PointLog> logs = pointLogMapper.selectList(new LambdaQueryWrapper<PointLog>()
                .gt(PointLog::getChange, 0));
        int pointsIssued = logs.stream().mapToInt(PointLog::getChange).sum();
        List<PointLog> allLogs = pointLogMapper.selectList(null);
        int exchangePoints = allLogs.stream().filter(l -> l.getChange() != null && l.getChange() < 0)
                .mapToInt(l -> -l.getChange()).sum();
        List<Student> allStudents = studentMapper.selectList(null);
        int totalPoints = allStudents.stream().mapToInt(s -> s.getPoints() == null ? 0 : s.getPoints()).sum();
        List<Work> scoredWorks = workMapper.selectList(new LambdaQueryWrapper<Work>().gt(Work::getScore, 0));
        double avgScore = scoredWorks.isEmpty() ? 0 : Math.round(scoredWorks.stream()
                .mapToInt(Work::getScore).average().orElse(0) * 10.0) / 10.0;
        long weekWorks = count(workMapper.selectCount(new LambdaQueryWrapper<Work>()
                .ge(Work::getSubmitTime, LocalDate.now().minusDays(6).atStartOfDay())));
        long teacherCount = teacherIds().size();

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("studentCount", studentCount);
        map.put("classCount", classCount);
        map.put("courseCount", courseCount);
        map.put("teacherCount", teacherCount);
        map.put("workCount", workCount);
        map.put("pendingWorkCount", pending);
        map.put("approvedWorkCount", approved);
        map.put("rejectedWorkCount", rejected);
        map.put("weekWorks", weekWorks);
        map.put("avgScore", avgScore);
        map.put("totalPoints", totalPoints);
        map.put("exchangePoints", exchangePoints);
        map.put("approvedRate", workCount == 0 ? 0 : Math.round(approved * 1000.0 / workCount) / 10.0);
        map.put("commentCount", commentCount);
        map.put("orderCount", orderCount);
        map.put("pointsIssued", pointsIssued);
        return map;
    }

    public List<Map<String, Object>> trend(int days) {
        int range = Math.max(3, Math.min(days, 30));
        LocalDate start = LocalDate.now().minusDays(range - 1L);
        List<Work> works = workMapper.selectList(new LambdaQueryWrapper<Work>()
                .ge(Work::getSubmitTime, start.atStartOfDay()));
        List<TeacherComment> comments = commentMapper.selectList(new LambdaQueryWrapper<TeacherComment>()
                .ge(TeacherComment::getCreateTime, start.atStartOfDay()));
        List<PointLog> logs = pointLogMapper.selectList(new LambdaQueryWrapper<PointLog>()
                .ge(PointLog::getCreateTime, start.atStartOfDay()));
        List<Work> auditedWorks = workMapper.selectList(new LambdaQueryWrapper<Work>()
                .ge(Work::getAuditedAt, start.atStartOfDay()));

        Map<String, Long> workMap = works.stream()
                .filter(w -> w.getSubmitTime() != null)
                .collect(Collectors.groupingBy(w -> w.getSubmitTime().toLocalDate().toString(), Collectors.counting()));
        Map<String, Long> commentMap = comments.stream()
                .filter(c -> c.getCreateTime() != null)
                .collect(Collectors.groupingBy(c -> c.getCreateTime().toLocalDate().toString(), Collectors.counting()));
        Map<String, Long> approvedMap = auditedWorks.stream()
                .filter(w -> w.getAuditedAt() != null)
                .collect(Collectors.groupingBy(w -> w.getAuditedAt().toLocalDate().toString(), Collectors.counting()));
        Map<String, Integer> pointMap = new HashMap<>();
        for (PointLog log : logs) {
            if (log.getCreateTime() == null) {
                continue;
            }
            String key = log.getCreateTime().toLocalDate().toString();
            pointMap.merge(key, log.getChange(), Integer::sum);
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < range; i++) {
            String date = start.plusDays(i).toString();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", date);
            item.put("works", workMap.getOrDefault(date, 0L));
            item.put("approved", approvedMap.getOrDefault(date, 0L));
            item.put("comments", commentMap.getOrDefault(date, 0L));
            item.put("points", pointMap.getOrDefault(date, 0));
            list.add(item);
        }
        return list;
    }

    public List<Map<String, Object>> courseDistribution() {
        List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>().orderByAsc(Course::getId));
        List<Work> works = workMapper.selectList(null);
        Map<Long, Long> counts = works.stream()
                .collect(Collectors.groupingBy(Work::getCourseId, Collectors.counting()));
        Map<Long, Long> approvedCounts = works.stream()
                .filter(w -> Objects.equals(w.getStatus(), 1))
                .collect(Collectors.groupingBy(Work::getCourseId, Collectors.counting()));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Course course : courses) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("courseId", course.getId());
            map.put("courseName", course.getCourseName());
            map.put("category", course.getCategory());
            map.put("workCount", counts.getOrDefault(course.getId(), 0L));
            map.put("approvedCount", approvedCounts.getOrDefault(course.getId(), 0L));
            list.add(map);
        }
        list.sort(Comparator.comparingLong(m -> -((Long) m.get("workCount"))));
        return list;
    }

    public List<Map<String, Object>> classActivity() {
        List<SchoolClass> classes = classMapper.selectList(new LambdaQueryWrapper<SchoolClass>()
                .orderByAsc(SchoolClass::getId));
        List<Student> students = studentMapper.selectList(null);
        List<Work> works = workMapper.selectList(null);
        List<TeacherComment> comments = commentMapper.selectList(null);
        Map<Long, List<Student>> studentGroups = students.stream()
                .collect(Collectors.groupingBy(Student::getClassId));
        Map<Long, Long> workCounts = new HashMap<>();
        for (Student student : students) {
            long count = works.stream().filter(w -> Objects.equals(w.getStudentId(), student.getId())).count();
            workCounts.merge(student.getClassId(), count, Long::sum);
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (SchoolClass c : classes) {
            List<Student> group = studentGroups.getOrDefault(c.getId(), new ArrayList<>());
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("classId", c.getId());
            map.put("className", c.getClassName());
            map.put("grade", c.getGrade());
            map.put("studentCount", group.size());
            map.put("workCount", workCounts.getOrDefault(c.getId(), 0L));
            List<Long> studentIds = group.stream().map(Student::getId).collect(Collectors.toList());
            long activeCount = works.stream()
                    .filter(w -> studentIds.contains(w.getStudentId()))
                    .map(Work::getStudentId).distinct().count();
            map.put("activeRate", group.isEmpty() ? 0
                    : Math.round(activeCount * 1000.0 / group.size()) / 10.0);
            map.put("commentCount", comments.stream()
                    .filter(comment -> studentIds.contains(comment.getStudentId())).count());
            map.put("points", group.stream().mapToInt(s -> s.getPoints() == null ? 0 : s.getPoints()).sum());
            list.add(map);
        }
        return list;
    }

    public List<Map<String, Object>> teacherWorkload() {
        List<Long> ids = teacherIds();
        List<Work> works = workMapper.selectList(null);
        List<TeacherComment> comments = commentMapper.selectList(null);
        List<Course> courses = courseMapper.selectList(null);
        List<CourseClass> courseClasses = courseClassMapper.selectList(null);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Long id : ids) {
            SysUser user = userMapper.selectById(id);
            if (user == null) {
                continue;
            }
            List<Course> own = courses.stream().filter(c -> Objects.equals(c.getTeacherId(), id))
                    .collect(Collectors.toList());
            List<Long> classIds = courseClasses.stream().filter(cc -> Objects.equals(cc.getTeacherId(), id))
                    .map(CourseClass::getClassId).distinct().collect(Collectors.toList());
            List<Long> ownCourseIds = own.stream().map(Course::getId).collect(Collectors.toList());
            long audits = works.stream().filter(w -> Objects.equals(w.getAuditedBy(), id)).count();
            long commentCount = comments.stream().filter(c -> Objects.equals(c.getTeacherId(), id)).count();
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("teacherId", id);
            map.put("teacherName", user.getRealName());
            map.put("subject", own.isEmpty() || own.get(0).getCategory() == null
                    ? "" : subjectOf(own.get(0).getCategory()));
            map.put("lessonCount", courseClasses.stream()
                    .filter(cc -> Objects.equals(cc.getTeacherId(), id))
                    .mapToInt(cc -> cc.getFinished() == null ? 0 : cc.getFinished()).sum());
            map.put("courseCount", own.size());
            map.put("classCount", classIds.size());
            map.put("courseNames", own.stream().map(Course::getCourseName).collect(Collectors.toList()));
            map.put("auditCount", audits);
            map.put("commentCount", commentCount);
            map.put("workCount", works.stream().filter(w -> ownCourseIds.contains(w.getCourseId())).count());
            list.add(map);
        }
        return list;
    }

    public byte[] export(String type) {
        StringBuilder sb = new StringBuilder();
        if ("class".equalsIgnoreCase(type)) {
            sb.append("\uFEFF班级,年级,学生数,作品数,积分\n");
            for (Map<String, Object> m : classActivity()) {
                sb.append(m.get("className")).append(',')
                        .append(m.get("grade")).append(',')
                        .append(m.get("studentCount")).append(',')
                        .append(m.get("workCount")).append(',')
                        .append(m.get("points")).append('\n');
            }
        } else if ("teacher".equalsIgnoreCase(type)) {
            sb.append("\uFEFF教师,课程数,班级数,审核作品,点评数\n");
            for (Map<String, Object> m : teacherWorkload()) {
                sb.append(m.get("teacherName")).append(',')
                        .append(m.get("courseCount")).append(',')
                        .append(m.get("classCount")).append(',')
                        .append(m.get("auditCount")).append(',')
                        .append(m.get("commentCount")).append('\n');
            }
        } else {
            sb.append("\uFEFF课程,类别,作品数\n");
            for (Map<String, Object> m : courseDistribution()) {
                sb.append(m.get("courseName")).append(',')
                        .append(m.get("category")).append(',')
                        .append(m.get("workCount")).append('\n');
            }
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public Map<String, Object> simpleSummary() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("overview", overview());
        map.put("trend", trend(7));
        map.put("courseDistribution", courseDistribution());
        map.put("classActivity", classActivity());
        map.put("teacherWorkload", teacherWorkload());
        map.put("generatedAt", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return map;
    }

    private List<Long> teacherIds() {
        List<Long> roleIds = roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getRoleCode, "teacher")).stream()
                .map(SysRole::getId).collect(Collectors.toList());
        if (roleIds.isEmpty()) {
            return new ArrayList<>();
        }
        return userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                        .in(SysUserRole::getRoleId, roleIds)).stream()
                .map(SysUserRole::getUserId).distinct().collect(Collectors.toList());
    }

    private String subjectOf(String category) {
        switch (category) {
            case "tech": return "信息技术";
            case "art": return "美术";
            case "sport": return "体育";
            case "read": return "阅读";
            default: return category;
        }
    }

    private long count(Long value) {
        return value == null ? 0 : value;
    }
}
