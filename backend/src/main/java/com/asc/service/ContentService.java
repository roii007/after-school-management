package com.asc.service;

import com.asc.common.BizException;
import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.dto.AuditDTO;
import com.asc.dto.CommentDTO;
import com.asc.dto.WorkSubmitDTO;
import com.asc.entity.CommentTemplate;
import com.asc.entity.Course;
import com.asc.entity.CourseClass;
import com.asc.entity.SchoolClass;
import com.asc.entity.Student;
import com.asc.entity.SysUser;
import com.asc.entity.TeacherComment;
import com.asc.entity.Work;
import com.asc.entity.WorkAudit;
import com.asc.entity.WorkMedia;
import com.asc.mapper.CommentTemplateMapper;
import com.asc.mapper.CourseClassMapper;
import com.asc.mapper.CourseMapper;
import com.asc.mapper.SchoolClassMapper;
import com.asc.mapper.StudentMapper;
import com.asc.mapper.SysUserMapper;
import com.asc.mapper.TeacherCommentMapper;
import com.asc.mapper.WorkAuditMapper;
import com.asc.mapper.WorkMapper;
import com.asc.mapper.WorkMediaMapper;
import com.asc.security.UserContext;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ContentService {

    private final WorkMapper workMapper;
    private final WorkMediaMapper mediaMapper;
    private final WorkAuditMapper auditMapper;
    private final TeacherCommentMapper commentMapper;
    private final CommentTemplateMapper templateMapper;
    private final StudentMapper studentMapper;
    private final CourseMapper courseMapper;
    private final CourseClassMapper courseClassMapper;
    private final SchoolClassMapper classMapper;
    private final SysUserMapper userMapper;
    private final PointService pointService;

    public PageResult<Map<String, Object>> pageWorks(PageQuery query, Long studentId) {
        LambdaQueryWrapper<Work> wrapper = new LambdaQueryWrapper<Work>()
                .eq(query.getStatus() != null, Work::getStatus, query.getStatus())
                .eq(query.getCourseId() != null, Work::getCourseId, query.getCourseId())
                .eq(studentId != null, Work::getStudentId, studentId)
                .and(StringUtils.hasText(query.getKeyword()), w -> {
                    w.like(Work::getTitle, query.getKeyword());
                    List<Long> studentIds = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                                    .like(Student::getStudentName, query.getKeyword())).stream()
                            .map(Student::getId).collect(Collectors.toList());
                    if (!studentIds.isEmpty()) {
                        w.or().in(Work::getStudentId, studentIds);
                    }
                })
                .orderByDesc(Work::getId);
        if (query.getClassId() != null) {
            List<Long> ids = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                            .eq(Student::getClassId, query.getClassId())).stream()
                    .map(Student::getId).collect(Collectors.toList());
            if (ids.isEmpty()) {
                return PageResult.of(new ArrayList<>(), 0, query.getPage(), query.getSize());
            }
            wrapper.in(Work::getStudentId, ids);
        }
        if (Objects.equals(UserContext.require().getDataScope(), 3)) {
            List<Long> courseIds = teacherCourseIds();
            if (courseIds.isEmpty()) {
                return PageResult.of(new ArrayList<>(), 0, query.getPage(), query.getSize());
            }
            wrapper.in(Work::getCourseId, courseIds);
        }
        Page<Work> page = workMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (Work work : page.getRecords()) {
            records.add(workMap(work, false));
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public Map<String, Object> getWork(Long id) {
        Work work = workMapper.selectById(id);
        if (work == null) {
            throw new BizException("作品不存在");
        }
        Map<String, Object> map = workMap(work, true);
        map.put("mediaList", mediaMapper.selectList(new LambdaQueryWrapper<WorkMedia>()
                .eq(WorkMedia::getWorkId, id).orderByAsc(WorkMedia::getSort)));
        map.put("comments", listComments(id));
        map.put("audits", auditMapper.selectList(new LambdaQueryWrapper<WorkAudit>()
                .eq(WorkAudit::getWorkId, id).orderByDesc(WorkAudit::getId)));
        return map;
    }

    @Transactional(rollbackFor = Exception.class)
    public Work submitWork(WorkSubmitDTO dto) {
        Student student = studentMapper.selectById(dto.getStudentId());
        if (student == null) {
            throw new BizException("学生不存在");
        }
        Course course = courseMapper.selectById(dto.getCourseId());
        if (course == null) {
            throw new BizException("课程不存在");
        }
        Work work = new Work();
        work.setStudentId(dto.getStudentId());
        work.setCourseId(dto.getCourseId());
        work.setLessonId(dto.getLessonId());
        work.setTitle(StringUtils.hasText(dto.getTitle()) ? dto.getTitle() : course.getCourseName() + " · 作品");
        work.setWorkType(dto.getWorkType() == null ? 1 : dto.getWorkType());
        work.setDescription(dto.getDescription());
        work.setStatus(0);
        work.setScore(0);
        work.setPoints(0);
        work.setLikeCount(0);
        work.setSubmitTime(LocalDateTime.now());
        String cover = dto.getCover();
        if (!StringUtils.hasText(cover) && dto.getMediaList() != null && !dto.getMediaList().isEmpty()) {
            cover = dto.getMediaList().get(0).getMediaUrl();
        }
        work.setCover(cover);
        workMapper.insert(work);

        if (dto.getMediaList() != null) {
            int sort = 0;
            for (WorkSubmitDTO.MediaItem item : dto.getMediaList()) {
                if (!StringUtils.hasText(item.getMediaUrl())) {
                    continue;
                }
                WorkMedia media = new WorkMedia();
                media.setWorkId(work.getId());
                media.setMediaType(item.getMediaType() == null ? work.getWorkType() : item.getMediaType());
                media.setMediaUrl(item.getMediaUrl());
                media.setThumbUrl(item.getThumbUrl());
                media.setFileSize(item.getFileSize());
                media.setDuration(item.getDuration());
                media.setSort(sort++);
                mediaMapper.insert(media);
            }
        }
        return work;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> auditWork(Long id, AuditDTO dto) {
        Work work = workMapper.selectById(id);
        if (work == null) {
            throw new BizException("作品不存在");
        }
        if (Objects.equals(work.getStatus(), 1)) {
            throw new BizException("作品已审核通过，无需重复审核");
        }
        if (!Objects.equals(dto.getResult(), 1) && !Objects.equals(dto.getResult(), 2)) {
            throw new BizException("审核结果不合法");
        }
        int points = 0;
        String level = dto.getLevel();
        if (Objects.equals(dto.getResult(), 1)) {
            points = dto.getScore() != null && dto.getScore() > 0
                    ? dto.getScore() : pointService.workApprovedScore();
            if (!StringUtils.hasText(level)) {
                level = "B";
            }
        }
        Work update = new Work();
        update.setId(id);
        update.setStatus(dto.getResult());
        update.setAuditRemark(dto.getRemark());
        update.setAuditedBy(UserContext.userId());
        update.setAuditedAt(LocalDateTime.now());
        update.setPoints(points);
        workMapper.updateById(update);

        WorkAudit audit = new WorkAudit();
        audit.setWorkId(id);
        audit.setAuditorId(UserContext.userId());
        audit.setResult(dto.getResult());
        audit.setRemark(dto.getRemark());
        audit.setLevel(level);
        auditMapper.insert(audit);

        if (points > 0) {
            pointService.award(work.getStudentId(), points, "WORK_APPROVED",
                    "作品《" + work.getTitle() + "》审核通过", work.getId(), UserContext.require().getRealName());
        }
        Map<String, Object> result = new HashMap<>();
        result.put("workId", id);
        result.put("status", dto.getResult());
        result.put("points", points);
        return result;
    }

    public void deleteWork(Long id) {
        workMapper.deleteById(id);
    }

    public PageResult<Map<String, Object>> pageComments(PageQuery query, Long workId, Long studentId) {
        LambdaQueryWrapper<TeacherComment> wrapper = new LambdaQueryWrapper<TeacherComment>()
                .eq(workId != null, TeacherComment::getWorkId, workId)
                .eq(studentId != null, TeacherComment::getStudentId, studentId)
                .eq(StringUtils.hasText(query.getLevel()), TeacherComment::getLevel, query.getLevel())
                .and(StringUtils.hasText(query.getKeyword()), w -> {
                    w.like(TeacherComment::getContent, query.getKeyword());
                    List<Long> workIds = workMapper.selectList(new LambdaQueryWrapper<Work>()
                                    .like(Work::getTitle, query.getKeyword())).stream()
                            .map(Work::getId).collect(Collectors.toList());
                    if (!workIds.isEmpty()) {
                        w.or().in(TeacherComment::getWorkId, workIds);
                    }
                    List<Long> studentIds = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                                    .like(Student::getStudentName, query.getKeyword())).stream()
                            .map(Student::getId).collect(Collectors.toList());
                    if (!studentIds.isEmpty()) {
                        w.or().in(TeacherComment::getStudentId, studentIds);
                    }
                })
                .orderByDesc(TeacherComment::getId);
        Page<TeacherComment> page = commentMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (TeacherComment comment : page.getRecords()) {
            records.add(commentMap(comment));
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public TeacherComment createComment(CommentDTO dto) {
        Work work = workMapper.selectById(dto.getWorkId());
        if (work == null) {
            throw new BizException("作品不存在");
        }
        if (!Objects.equals(work.getStatus(), 1)) {
            throw new BizException("作品尚未审核通过，暂不可点评");
        }
        String level = StringUtils.hasText(dto.getLevel()) ? dto.getLevel().toUpperCase() : "B";
        int score = dto.getScore() != null && dto.getScore() > 0 ? dto.getScore() : pointService.commentScore(level);
        TeacherComment comment = new TeacherComment();
        comment.setWorkId(work.getId());
        comment.setStudentId(work.getStudentId());
        comment.setTeacherId(UserContext.userId());
        comment.setLevel(level);
        comment.setContent(dto.getContent());
        comment.setScore(score);
        commentMapper.insert(comment);

        pointService.award(work.getStudentId(), score, "COMMENT_" + level,
                "作品《" + work.getTitle() + "》教师点评（" + level + "）", comment.getId(),
                UserContext.require().getRealName());

        if (dto.getTemplateId() != null) {
            CommentTemplate template = templateMapper.selectById(dto.getTemplateId());
            if (template != null) {
                CommentTemplate t = new CommentTemplate();
                t.setId(template.getId());
                t.setUseCount((template.getUseCount() == null ? 0 : template.getUseCount()) + 1);
                templateMapper.updateById(t);
            }
        }
        return comment;
    }

    public void updateComment(TeacherComment comment) {
        commentMapper.updateById(comment);
    }

    public void deleteComment(Long id) {
        commentMapper.deleteById(id);
    }

    public List<Map<String, Object>> listComments(Long workId) {
        List<Map<String, Object>> comments = new ArrayList<>();
        for (TeacherComment comment : commentMapper.selectList(new LambdaQueryWrapper<TeacherComment>()
                .eq(TeacherComment::getWorkId, workId).orderByDesc(TeacherComment::getId))) {
            comments.add(commentMap(comment));
        }
        return comments;
    }

    public List<CommentTemplate> listTemplates() {
        return templateMapper.selectList(new LambdaQueryWrapper<CommentTemplate>()
                .orderByAsc(CommentTemplate::getLevel).orderByDesc(CommentTemplate::getId));
    }

    public CommentTemplate saveTemplate(CommentTemplate template) {
        if (template.getId() == null) {
            template.setUseCount(0);
            template.setLevel(StringUtils.hasText(template.getLevel()) ? template.getLevel() : "B");
            templateMapper.insert(template);
        } else {
            templateMapper.updateById(template);
        }
        return template;
    }

    public void deleteTemplate(Long id) {
        templateMapper.deleteById(id);
    }

    private List<Long> teacherCourseIds() {
        Long uid = UserContext.userId();
        List<Long> direct = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                        .eq(Course::getTeacherId, uid)).stream()
                .map(Course::getId).collect(Collectors.toList());
        List<Long> bound = courseClassMapper.selectList(new LambdaQueryWrapper<CourseClass>()
                        .eq(CourseClass::getTeacherId, uid)).stream()
                .map(CourseClass::getCourseId).collect(Collectors.toList());
        direct.addAll(bound);
        return direct.stream().distinct().collect(Collectors.toList());
    }

    private Map<String, Object> workMap(Work work, boolean detail) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", work.getId());
        map.put("studentId", work.getStudentId());
        Student student = studentMapper.selectById(work.getStudentId());
        map.put("studentName", student == null ? null : student.getStudentName());
        map.put("studentNo", student == null ? null : student.getStudentNo());
        map.put("classId", student == null ? null : student.getClassId());
        SchoolClass clazz = student == null || student.getClassId() == null ? null : classMapper.selectById(student.getClassId());
        map.put("className", clazz == null ? null : clazz.getClassName());
        map.put("courseId", work.getCourseId());
        Course course = courseMapper.selectById(work.getCourseId());
        map.put("courseName", course == null ? null : course.getCourseName());
        map.put("teacherId", course == null ? null : course.getTeacherId());
        SysUser teacher = course == null ? null : userMapper.selectById(course.getTeacherId());
        map.put("teacherName", teacher == null ? null : teacher.getRealName());
        map.put("lessonId", work.getLessonId());
        map.put("title", work.getTitle());
        map.put("workType", work.getWorkType());
        map.put("cover", work.getCover());
        map.put("description", work.getDescription());
        map.put("status", work.getStatus());
        map.put("score", work.getScore());
        map.put("points", work.getPoints());
        map.put("auditRemark", work.getAuditRemark());
        SysUser auditor = work.getAuditedBy() == null ? null : userMapper.selectById(work.getAuditedBy());
        map.put("auditedBy", auditor == null ? null : auditor.getRealName());
        map.put("auditedAt", work.getAuditedAt());
        map.put("submitTime", work.getSubmitTime());
        map.put("likeCount", work.getLikeCount());
        if (detail) {
            List<WorkMedia> medias = mediaMapper.selectList(new LambdaQueryWrapper<WorkMedia>()
                    .eq(WorkMedia::getWorkId, work.getId()).orderByAsc(WorkMedia::getSort));
            if (!medias.isEmpty()) {
                map.put("cover", medias.get(0).getMediaUrl());
            }
        }
        map.put("commentCount", commentMapper.selectCount(new LambdaQueryWrapper<TeacherComment>()
                .eq(TeacherComment::getWorkId, work.getId())));
        return map;
    }

    private Map<String, Object> commentMap(TeacherComment comment) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", comment.getId());
        map.put("workId", comment.getWorkId());
        Work work = workMapper.selectById(comment.getWorkId());
        map.put("workTitle", work == null ? null : work.getTitle());
        map.put("workCover", work == null ? null : work.getCover());
        map.put("studentId", comment.getStudentId());
        Student student = studentMapper.selectById(comment.getStudentId());
        map.put("studentName", student == null ? null : student.getStudentName());
        map.put("teacherId", comment.getTeacherId());
        SysUser teacher = userMapper.selectById(comment.getTeacherId());
        map.put("teacherName", teacher == null ? null : teacher.getRealName());
        map.put("level", comment.getLevel());
        map.put("content", comment.getContent());
        map.put("score", comment.getScore());
        map.put("createTime", comment.getCreateTime());
        map.put("createdAt", comment.getCreateTime());
        return map;
    }
}
