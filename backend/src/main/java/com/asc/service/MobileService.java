package com.asc.service;

import com.asc.common.BizException;
import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.dto.BindDTO;
import com.asc.dto.WorkSubmitDTO;
import com.asc.entity.BindLog;
import com.asc.entity.Course;
import com.asc.entity.CourseClass;
import com.asc.entity.ExchangeOrder;
import com.asc.entity.PointAccount;
import com.asc.entity.Prize;
import com.asc.entity.School;
import com.asc.entity.SchoolClass;
import com.asc.entity.Student;
import com.asc.entity.TeacherComment;
import com.asc.entity.UserStudentRelation;
import com.asc.entity.Work;
import com.asc.mapper.BindLogMapper;
import com.asc.mapper.CourseClassMapper;
import com.asc.mapper.CourseMapper;
import com.asc.mapper.ExchangeOrderMapper;
import com.asc.mapper.PointAccountMapper;
import com.asc.mapper.PrizeMapper;
import com.asc.mapper.SchoolClassMapper;
import com.asc.mapper.SchoolMapper;
import com.asc.mapper.StudentMapper;
import com.asc.mapper.TeacherCommentMapper;
import com.asc.mapper.UserStudentRelationMapper;
import com.asc.mapper.WorkMapper;
import com.asc.security.UserContext;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MobileService {

    private final StudentMapper studentMapper;
    private final SchoolClassMapper classMapper;
    private final CourseMapper courseMapper;
    private final CourseClassMapper courseClassMapper;
    private final WorkMapper workMapper;
    private final TeacherCommentMapper commentMapper;
    private final UserStudentRelationMapper relationMapper;
    private final BindLogMapper bindLogMapper;
    private final PointAccountMapper accountMapper;
    private final SchoolMapper schoolMapper;
    private final ExchangeOrderMapper orderMapper;
    private final PrizeMapper prizeMapper;
    private final ContentService contentService;
    private final PointService pointService;

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> bind(BindDTO dto) {
        Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, dto.getStudentNo()).last("limit 1"));
        if (student == null) {
            throw new BizException("学号不存在，请核对后重试");
        }
        if (StringUtils.hasText(student.getGuardianPhone())
                && !student.getGuardianPhone().equals(dto.getGuardianPhone())) {
            throw new BizException("监护人手机号与学籍信息不一致");
        }
        Long exists = relationMapper.selectCount(new LambdaQueryWrapper<UserStudentRelation>()
                .eq(UserStudentRelation::getUserId, UserContext.userId())
                .eq(UserStudentRelation::getStudentId, student.getId()));
        if (exists == null || exists == 0) {
            UserStudentRelation relation = new UserStudentRelation();
            relation.setUserId(UserContext.userId());
            relation.setStudentId(student.getId());
            relation.setRelation(StringUtils.hasText(dto.getRelation()) ? dto.getRelation() : "家长");
            relation.setIsDefault(1);
            relationMapper.insert(relation);
        }
        Student update = new Student();
        update.setId(student.getId());
        update.setBindStatus(1);
        studentMapper.updateById(update);

        BindLog log = new BindLog();
        log.setStudentId(student.getId());
        log.setUserId(UserContext.userId());
        log.setStudentNo(student.getStudentNo());
        log.setGuardian(student.getGuardian());
        log.setPhone(dto.getGuardianPhone());
        log.setStatus("成功");
        bindLogMapper.insert(log);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentId", student.getId());
        result.put("studentName", student.getStudentName());
        result.put("studentNo", student.getStudentNo());
        SchoolClass schoolClass = classMapper.selectById(student.getClassId());
        result.put("className", schoolClass == null ? null : schoolClass.getClassName());
        return result;
    }

    public Map<String, Object> parentHome() {
        List<Map<String, Object>> children = new ArrayList<>();
        List<UserStudentRelation> relations = relationMapper.selectList(new LambdaQueryWrapper<UserStudentRelation>()
                .eq(UserStudentRelation::getUserId, UserContext.userId()));
        for (UserStudentRelation relation : relations) {
            Student student = studentMapper.selectById(relation.getStudentId());
            if (student == null) {
                continue;
            }
            Map<String, Object> child = new LinkedHashMap<>();
            child.put("studentId", student.getId());
            child.put("studentName", student.getStudentName());
            child.put("studentNo", student.getStudentNo());
            SchoolClass schoolClass = classMapper.selectById(student.getClassId());
            child.put("className", schoolClass == null ? null : schoolClass.getClassName());
            child.put("grade", schoolClass == null ? null : schoolClass.getGrade());
            School school = schoolClass == null || schoolClass.getSchoolId() == null
                    ? null : schoolMapper.selectById(schoolClass.getSchoolId());
            child.put("schoolName", school == null ? null : school.getSchoolName());
            child.put("points", student.getPoints());
            child.put("courses", studentCourses(student.getClassId()));
            child.put("avatar", null);
            child.put("isDefault", relation.getIsDefault());
            child.put("relation", relation.getRelation());
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(5);
            PageResult<Map<String, Object>> works = contentService.pageWorks(query, student.getId());
            child.put("recentWorks", works.getRecords());
            child.put("workCount", works.getTotal());
            Long commentCount = commentMapper.selectCount(new LambdaQueryWrapper<TeacherComment>()
                    .eq(TeacherComment::getStudentId, student.getId()));
            child.put("commentCount", commentCount == null ? 0 : commentCount);
            children.add(child);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("children", children);
        result.put("bound", !children.isEmpty());
        return result;
    }

    public PageResult<Map<String, Object>> parentWorks(Long studentId, PageQuery query) {
        checkRelation(studentId);
        PageQuery q = query == null ? new PageQuery() : query;
        PageResult<Map<String, Object>> result = contentService.pageWorks(q, studentId);
        for (Map<String, Object> record : result.getRecords()) {
            record.put("comments", contentService.listComments(((Number) record.get("id")).longValue()));
        }
        return result;
    }

    public Map<String, Object> parentPoints(Long studentId) {
        checkRelation(studentId);
        Student student = studentMapper.selectById(studentId);
        PointAccount account = accountMapper.selectOne(new LambdaQueryWrapper<PointAccount>()
                .eq(PointAccount::getStudentId, studentId));
        PageQuery query = new PageQuery();
        query.setPage(1);
        query.setSize(20);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentName", student == null ? null : student.getStudentName());
        result.put("account", account);
        result.put("logs", pointService.pageLogs(query, studentId).getRecords());
        List<Map<String, Object>> orders = new ArrayList<>();
        for (ExchangeOrder order : orderMapper.selectList(new LambdaQueryWrapper<ExchangeOrder>()
                .eq(ExchangeOrder::getStudentId, studentId).orderByDesc(ExchangeOrder::getId).last("limit 20"))) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", order.getId());
            map.put("orderNo", order.getOrderNo());
            map.put("points", order.getPoints());
            map.put("status", order.getStatus());
            map.put("createTime", order.getCreateTime());
            Prize prize = order.getPrizeId() == null ? null : prizeMapper.selectById(order.getPrizeId());
            map.put("prizeName", prize == null ? null : prize.getPrizeName());
            orders.add(map);
        }
        result.put("orders", orders);
        return result;
    }

    private List<Map<String, Object>> studentCourses(Long classId) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (classId == null) {
            return list;
        }
        for (CourseClass cc : courseClassMapper.selectList(new LambdaQueryWrapper<CourseClass>()
                .eq(CourseClass::getClassId, classId))) {
            Course course = courseMapper.selectById(cc.getCourseId());
            if (course == null) {
                continue;
            }
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", course.getId());
            map.put("courseName", course.getCourseName());
            map.put("cover", course.getCover());
            map.put("category", course.getCategory());
            map.put("intro", course.getIntro());
            map.put("totalLesson", cc.getLessonTotal());
            map.put("finishedLesson", cc.getFinished());
            list.add(map);
        }
        return list;
    }

    public Map<String, Object> teacherHome() {
        List<Map<String, Object>> classes = teacherClasses();
        PageQuery pendingQuery = new PageQuery();
        pendingQuery.setPage(1);
        pendingQuery.setSize(5);
        pendingQuery.setStatus(0);
        PageResult<Map<String, Object>> pending = contentService.pageWorks(pendingQuery, null);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("teacherName", UserContext.require().getRealName());
        result.put("classes", classes);
        result.put("classCount", classes.size());
        result.put("pendingWorks", pending.getRecords());
        result.put("pendingCount", pending.getTotal());

        PageQuery recentQuery = new PageQuery();
        recentQuery.setPage(1);
        recentQuery.setSize(5);
        PageResult<Map<String, Object>> recent = contentService.pageWorks(recentQuery, null);
        result.put("recentWorks", recent.getRecords());
        return result;
    }

    public List<Map<String, Object>> teacherClasses() {
        Long uid = UserContext.userId();
        List<CourseClass> bindings = courseClassMapper.selectList(new LambdaQueryWrapper<CourseClass>()
                .eq(CourseClass::getTeacherId, uid).orderByAsc(CourseClass::getId));
        Map<Long, List<CourseClass>> groups = bindings.stream()
                .collect(Collectors.groupingBy(CourseClass::getClassId, LinkedHashMap::new, Collectors.toList()));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map.Entry<Long, List<CourseClass>> entry : groups.entrySet()) {
            SchoolClass schoolClass = classMapper.selectById(entry.getKey());
            if (schoolClass == null) {
                continue;
            }
            List<String> courseNames = entry.getValue().stream()
                    .map(cc -> {
                        var course = courseMapper.selectById(cc.getCourseId());
                        return course == null ? null : course.getCourseName();
                    }).filter(Objects::nonNull).collect(Collectors.toList());
            Long studentCount = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                    .eq(Student::getClassId, schoolClass.getId()));
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("classId", schoolClass.getId());
            map.put("className", schoolClass.getClassName());
            map.put("grade", schoolClass.getGrade());
            map.put("room", schoolClass.getRoom());
            map.put("studentCount", studentCount == null ? 0 : studentCount);
            map.put("courses", courseNames);
            list.add(map);
        }
        return list;
    }

    public PageResult<Map<String, Object>> classWorks(Long classId, Integer status) {
        PageQuery query = new PageQuery();
        query.setClassId(classId);
        query.setStatus(status);
        query.setPage(1);
        query.setSize(50);
        return contentService.pageWorks(query, null);
    }

    public Work submitWork(WorkSubmitDTO dto) {
        return contentService.submitWork(dto);
    }

    private void checkRelation(Long studentId) {
        Long count = relationMapper.selectCount(new LambdaQueryWrapper<UserStudentRelation>()
                .eq(UserStudentRelation::getUserId, UserContext.userId())
                .eq(UserStudentRelation::getStudentId, studentId));
        if (count == null || count == 0) {
            throw new BizException(403, "未绑定该学生，无法查看");
        }
    }
}
