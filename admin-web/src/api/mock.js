import { loadDb, persist, resetDb, uid, now } from './mockdb'

const SESSION_KEY = 'asc_session'
const LATENCY = 120

function clone(v) {
  return JSON.parse(JSON.stringify(v))
}

function respond(data) {
  return new Promise((resolve) => {
    setTimeout(() => resolve(clone(data)), LATENCY)
  })
}

function db() {
  return loadDb()
}

function save(d) {
  persist(d)
}

function pageOf(list, { page = 1, pageSize = 10, filters = {}, keyword = '', keys = [] } = {}) {
  let rows = list.slice()
  if (keyword && keys.length) {
    const kw = String(keyword).trim().toLowerCase()
    rows = rows.filter((r) => keys.some((k) => String(r[k] || '').toLowerCase().includes(kw)))
  }
  Object.entries(filters || {}).forEach(([k, v]) => {
    if (v === '' || v === null || v === undefined || v === '全部') return
    rows = rows.filter((r) => String(r[k]) === String(v))
  })
  const total = rows.length
  const start = (page - 1) * pageSize
  return { total, list: rows.slice(start, start + pageSize) }
}

function classLabel(d, classId) {
  const c = d.classes.find((x) => x.id === Number(classId))
  return c ? c.name : '—'
}

function decorateStudent(d, s) {
  return { ...s, className: classLabel(d, s.classId), schoolName: (d.schools.find((x) => x.id === s.schoolId) || {}).name || '' }
}

/* ------------------------------ 认证 ------------------------------ */
export function login({ username, password }) {
  const d = db()
  const user = d.users.find((u) => u.username === username)
  if (!user || password !== '123456') {
    return Promise.reject(new Error('账号或密码错误（演示环境统一密码：123456）'))
  }
  if (!user.status) {
    return Promise.reject(new Error('账号已被停用，请联系管理员'))
  }
  const session = {
    userId: user.id,
    username: user.username,
    name: user.name,
    roleCode: user.roleCode,
    roleName: user.roleName,
    schoolId: user.schoolId,
    teacherId: user.roleCode === 'teacher' ? (user.username === 'teacher01' ? 1 : 5) : null,
    token: 'mock-jwt.' + btoa(unescape(encodeURIComponent(user.username + ':' + Date.now())))
  }
  localStorage.setItem(SESSION_KEY, JSON.stringify(session))
  user.lastLogin = now(0, new Date().getHours(), new Date().getMinutes())
  save(d)
  return respond(session)
}

export function logout() {
  localStorage.removeItem(SESSION_KEY)
  return respond(true)
}

export function getSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY) || 'null')
  } catch (e) {
    return null
  }
}

/* ------------------------------ 工作台 ------------------------------ */
export function getDashboard() {
  const d = db()
  const pendingWorks = d.works.filter((w) => w.status === 'pending')
  const approved = d.works.filter((w) => w.status === 'approved')
  const totalPoints = d.students.reduce((s, x) => s + x.points, 0)
  const days = []
  for (let i = 6; i >= 0; i--) {
    const day = now(i).slice(0, 10)
    const label = day.slice(5)
    days.push({
      label,
      submitted: d.works.filter((w) => w.submitAt.slice(0, 10) === day).length,
      approved: d.works.filter((w) => w.auditedAt && w.auditedAt.slice(0, 10) === day).length
    })
  }
  return respond({
    studentCount: d.students.length,
    teacherCount: d.teachers.length,
    courseCount: d.courses.filter((c) => c.status === '开课中').length,
    classCount: d.classes.length,
    workCount: d.works.length,
    pendingCount: pendingWorks.length,
    approvedRate: d.works.length ? Math.round((approved.length / d.works.length) * 100) : 0,
    totalPoints,
    exchangeCount: d.orders.filter((o) => o.status !== 'rejected').length,
    trend: days,
    pendingList: pendingWorks.slice(0, 4).map((w) => ({
      id: w.id, title: w.title, studentName: w.studentName,
      courseName: (d.courses.find((c) => c.id === w.courseId) || {}).name,
      submitAt: w.submitAt, cover: w.cover, type: w.type
    })),
    latestComments: d.comments.slice(-4).reverse().map((c) => ({
      ...c,
      cover: (d.works.find((w) => w.id === c.workId) || {}).cover
    })),
    ranking: d.students.slice().sort((a, b) => b.points - a.points).slice(0, 5).map((s, i) => ({
      rank: i + 1, name: s.name, className: classLabel(d, s.classId), points: s.points
    }))
  })
}

/* ------------------------------ 学籍 ------------------------------ */
export function listStudents(params = {}) {
  const d = db()
  const res = pageOf(d.students.map((s) => decorateStudent(d, s)), {
    ...params,
    keys: ['name', 'no', 'guardian', 'phone']
  })
  return respond(res)
}

export function saveStudent(payload) {
  const d = db()
  if (payload.id) {
    const idx = d.students.findIndex((s) => s.id === payload.id)
    d.students[idx] = { ...d.students[idx], ...payload }
  } else {
    const no = payload.no || '2024' + String(1000 + uid(d.students)).slice(-4)
    const cls = d.classes.find((c) => c.id === Number(payload.classId))
    d.students.push({
      id: uid(d.students),
      no,
      name: payload.name,
      gender: payload.gender || '男',
      classId: Number(payload.classId),
      schoolId: cls ? cls.schoolId : 1,
      guardian: payload.guardian || '',
      phone: payload.phone || '',
      bindStatus: payload.bindStatus || '未绑定',
      points: payload.points || 0,
      status: 1,
      createdAt: now(0, 10, 0)
    })
    if (cls) cls.studentCount = d.students.filter((s) => s.classId === cls.id).length
  }
  save(d)
  return respond(true)
}

export function deleteStudent(id) {
  const d = db()
  const stu = d.students.find((s) => s.id === id)
  d.students = d.students.filter((s) => s.id !== id)
  if (stu) {
    const cls = d.classes.find((c) => c.id === stu.classId)
    if (cls) cls.studentCount = d.students.filter((s) => s.classId === cls.id).length
  }
  save(d)
  return respond(true)
}

export function importStudents(rows) {
  const d = db()
  const created = []
  rows.forEach((r) => {
    const cls = d.classes.find((c) => c.name === r.className)
    if (!cls || !r.name) return
    const stu = {
      id: uid(d.students) + created.length,
      no: r.no || '2024' + String(1000 + d.students.length + created.length),
      name: r.name,
      gender: r.gender || '男',
      classId: cls.id,
      schoolId: cls.schoolId,
      guardian: r.guardian || '',
      phone: r.phone || '',
      bindStatus: '未绑定',
      points: 0,
      status: 1,
      createdAt: now(0, 11, 0)
    }
    created.push(stu)
    d.students.push(stu)
    cls.studentCount = d.students.filter((s) => s.classId === cls.id).length
  })
  save(d)
  return respond({ success: created.length, failed: rows.length - created.length })
}

export function transferStudents(ids, classId) {
  const d = db()
  const cls = d.classes.find((c) => c.id === Number(classId))
  d.students.forEach((s) => {
    if (ids.includes(s.id)) {
      s.classId = cls.id
      s.schoolId = cls.schoolId
    }
  })
  d.classes.forEach((c) => {
    c.studentCount = d.students.filter((s) => s.classId === c.id).length
  })
  save(d)
  return respond(true)
}

export function listClasses(params = {}) {
  const d = db()
  const rows = d.classes.map((c) => ({
    ...c,
    schoolName: (d.schools.find((s) => s.id === c.schoolId) || {}).name,
    headTeacherName: (d.teachers.find((t) => t.id === c.headTeacherId) || {}).name,
    studentCount: d.students.filter((s) => s.classId === c.id).length,
    courseCount: d.courseClasses.filter((cc) => cc.classId === c.id).length
  }))
  return respond(pageOf(rows, { ...params, keys: ['name', 'grade'] }))
}

export function saveClass(payload) {
  const d = db()
  if (payload.id) {
    const idx = d.classes.findIndex((c) => c.id === payload.id)
    d.classes[idx] = { ...d.classes[idx], ...payload }
  } else {
    d.classes.push({
      id: uid(d.classes),
      schoolId: Number(payload.schoolId) || 1,
      grade: payload.grade,
      name: payload.name,
      headTeacherId: Number(payload.headTeacherId) || null,
      room: payload.room || '',
      studentCount: 0,
      status: 1
    })
  }
  save(d)
  return respond(true)
}

export function deleteClass(id) {
  const d = db()
  if (d.students.some((s) => s.classId === id)) {
    return Promise.reject(new Error('该班级下仍有学生，请先调班后再删除'))
  }
  d.classes = d.classes.filter((c) => c.id !== id)
  save(d)
  return respond(true)
}

/* ------------------------------ 教务 ------------------------------ */
export function listTeachers(params = {}) {
  const d = db()
  const rows = d.teachers.map((t) => ({
    ...t,
    courseNames: d.courses.filter((c) => c.teacherId === t.id).map((c) => c.name).join('、'),
    classCount: new Set(d.courseClasses.filter((cc) => cc.teacherId === t.id).map((cc) => cc.classId)).size
  }))
  return respond(pageOf(rows, { ...params, keys: ['name', 'subject', 'phone'] }))
}

export function saveTeacher(payload) {
  const d = db()
  if (payload.id) {
    const idx = d.teachers.findIndex((t) => t.id === payload.id)
    d.teachers[idx] = { ...d.teachers[idx], ...payload }
  } else {
    d.teachers.push({
      id: uid(d.teachers), name: payload.name, gender: payload.gender || '男',
      subject: payload.subject, phone: payload.phone, title: payload.title || '教师',
      courseIds: [], status: 1
    })
  }
  save(d)
  return respond(true)
}

export function deleteTeacher(id) {
  const d = db()
  const count = d.courses.filter((c) => c.teacherId === id).length
  if (count) return Promise.reject(new Error('该教师仍有关联课程，无法删除'))
  d.teachers = d.teachers.filter((t) => t.id !== id)
  save(d)
  return respond(true)
}

export function listCourses(params = {}) {
  const d = db()
  const rows = d.courses.map((c) => ({
    ...c,
    teacherName: (d.teachers.find((t) => t.id === c.teacherId) || {}).name,
    classNames: c.classIds.map((id) => classLabel(d, id)).join('、'),
    studentCount: d.students.filter((s) => c.classIds.includes(s.classId)).length,
    workCount: d.works.filter((w) => w.courseId === c.id).length,
    approvedCount: d.works.filter((w) => w.courseId === c.id && w.status === 'approved').length,
    finishedLesson: (d.courseClasses.filter((cc) => cc.courseId === c.id)[0] || {}).finished || 0
  }))
  return respond(pageOf(rows, { ...params, keys: ['name', 'code', 'teacherName'] }))
}

export function saveCourse(payload) {
  const d = db()
  if (payload.id) {
    const idx = d.courses.findIndex((c) => c.id === payload.id)
    const classIds = (payload.classIds || []).map(Number)
    d.courses[idx] = { ...d.courses[idx], ...payload, classIds }
    // 同步课程-班级
    d.courseClasses = d.courseClasses.filter((cc) => cc.courseId !== payload.id)
    classIds.forEach((cid) => {
      d.courseClasses.push({
        id: uid(d.courseClasses),
        courseId: payload.id,
        classId: cid,
        teacherId: Number(payload.teacherId),
        lessonTotal: payload.totalLesson || 16,
        finished: 0,
        weekday: '周三',
        timeRange: '16:30-17:15',
        startDate: '2024-09-09',
        endDate: '2025-01-10',
        status: '进行中'
      })
    })
  } else {
    const id = uid(d.courses)
    const classIds = (payload.classIds || []).map(Number)
    d.courses.push({
      id,
      code: 'C2024' + String(id).padStart(3, '0'),
      name: payload.name,
      category: payload.category,
      teacherId: Number(payload.teacherId),
      totalLesson: payload.totalLesson || 16,
      classIds,
      status: payload.status || '开课中',
      term: d.settings.term,
      intro: payload.intro || '',
      cover: payload.cover || ''
    })
    classIds.forEach((cid) => {
      d.courseClasses.push({
        id: uid(d.courseClasses),
        courseId: id, classId: cid, teacherId: Number(payload.teacherId),
        lessonTotal: payload.totalLesson || 16, finished: 0,
        weekday: '周三', timeRange: '16:30-17:15',
        startDate: '2024-09-09', endDate: '2025-01-10', status: '进行中'
      })
    })
  }
  save(d)
  return respond(true)
}

export function deleteCourse(id) {
  const d = db()
  d.courses = d.courses.filter((c) => c.id !== id)
  d.courseClasses = d.courseClasses.filter((cc) => cc.courseId !== id)
  save(d)
  return respond(true)
}

export function listCourseClasses(courseId) {
  const d = db()
  const rows = d.courseClasses
    .filter((cc) => (courseId ? cc.courseId === Number(courseId) : true))
    .map((cc) => ({
      ...cc,
      courseName: (d.courses.find((c) => c.id === cc.courseId) || {}).name,
      className: classLabel(d, cc.classId),
      teacherName: (d.teachers.find((t) => t.id === cc.teacherId) || {}).name,
      studentCount: d.students.filter((s) => s.classId === cc.classId).length
    }))
  return respond(rows)
}

export function listLessons({ courseId, classId } = {}) {
  const d = db()
  let rows = d.lessons.slice()
  if (courseId) rows = rows.filter((l) => l.courseId === Number(courseId))
  if (classId) rows = rows.filter((l) => l.classId === Number(classId))
  return respond(
    rows
      .map((l) => ({
        ...l,
        courseName: (d.courses.find((c) => c.id === l.courseId) || {}).name,
        className: classLabel(d, l.classId)
      }))
      .sort((a, b) => a.courseId - b.courseId || a.lessonNo - b.lessonNo)
  )
}

export function saveLesson(payload) {
  const d = db()
  if (payload.id) {
    const idx = d.lessons.findIndex((l) => l.id === payload.id)
    d.lessons[idx] = { ...d.lessons[idx], ...payload }
  }
  save(d)
  return respond(true)
}

/* ------------------------------ 内容 ------------------------------ */
export function listWorks(params = {}) {
  const d = db()
  const rows = d.works.map((w) => ({
    ...w,
    courseName: (d.courses.find((c) => c.id === w.courseId) || {}).name,
    className: classLabel(d, w.classId),
    commentCount: d.comments.filter((c) => c.workId === w.id).length
  }))
  return respond(pageOf(rows, { ...params, keys: ['title', 'studentName', 'courseName'] }))
}

function grantPoints(d, studentId, change, type, reason) {
  const stu = d.students.find((s) => s.id === studentId)
  if (!stu) return
  stu.points = Math.max(0, stu.points + change)
  d.pointLogs.push({
    id: uid(d.pointLogs), studentId, studentName: stu.name, change, type, reason,
    balance: stu.points, createdAt: now(0, new Date().getHours(), new Date().getMinutes()), operator: '系统'
  })
}

export function auditWork({ id, pass, remark, level }) {
  const d = db()
  const work = d.works.find((w) => w.id === id)
  if (!work) return Promise.reject(new Error('作品不存在'))
  if (work.status !== 'pending') return Promise.reject(new Error('该作品已完成审核'))
  work.status = pass ? 'approved' : 'rejected'
  work.auditRemark = remark || (pass ? '审核通过' : '请补充创作说明后重新提交')
  work.auditedBy = '当前审核员'
  work.auditedAt = now(0, new Date().getHours(), new Date().getMinutes())
  work.score = pass ? (level === 'A' ? 95 : level === 'C' ? 80 : 90) : 0
  if (pass) {
    const rule = d.pointRules.find((r) => r.event === 'WORK_APPROVED' && r.enabled)
    const pts = rule ? rule.points : 10
    work.points = pts
    grantPoints(d, work.studentId, pts, '作品审核通过', '作品《' + work.title + '》审核通过')
  }
  save(d)
  return respond(true)
}

export function getWork(id) {
  const d = db()
  const w = d.works.find((x) => x.id === Number(id))
  if (!w) return Promise.reject(new Error('作品不存在'))
  return respond({
    ...w,
    courseName: (d.courses.find((c) => c.id === w.courseId) || {}).name,
    className: classLabel(d, w.classId),
    studentNo: (d.students.find((s) => s.id === w.studentId) || {}).no,
    comments: d.comments.filter((c) => c.workId === w.id)
  })
}

export function listComments(params = {}) {
  const d = db()
  const rows = d.comments.map((c) => ({
    ...c,
    workCover: (d.works.find((w) => w.id === c.workId) || {}).cover,
    levelText: { A: 'A · 优秀', B: 'B · 良好', C: 'C · 合格' }[c.level]
  }))
  return respond(pageOf(rows, { ...params, keys: ['content', 'studentName', 'workTitle'] }))
}

export function createComment({ workId, content, level, score }) {
  const d = db()
  const work = d.works.find((w) => w.id === Number(workId))
  if (!work) return Promise.reject(new Error('作品不存在'))
  const course = d.courses.find((c) => c.id === work.courseId) || {}
  const teacher = d.teachers.find((t) => t.id === course.teacherId) || { name: '教师' }
  const lv = level || 'B'
  d.comments.push({
    id: uid(d.comments), workId: work.id, workTitle: work.title,
    studentId: work.studentId, studentName: work.studentName,
    teacherId: teacher.id || 0, teacherName: teacher.name,
    level: lv, content,
    score: score === undefined ? (lv === 'A' ? 15 : lv === 'B' ? 10 : 5) : Number(score),
    createdAt: now(0, new Date().getHours(), new Date().getMinutes())
  })
  const rule = d.pointRules.find((r) => r.event === 'COMMENT_' + lv && r.enabled)
  if (rule) {
    grantPoints(d, work.studentId, rule.points, '教师点评 ' + lv + ' 级', '作品《' + work.title + '》教师点评奖励')
  }
  save(d)
  return respond(true)
}

export function deleteComment(id) {
  const d = db()
  d.comments = d.comments.filter((c) => c.id !== id)
  save(d)
  return respond(true)
}

export function listTemplates() {
  const d = db()
  return respond(
    d.commentTemplates.map((t) => ({
      ...t,
      levelText: { A: 'A · 优秀', B: 'B · 良好', C: 'C · 合格' }[t.level]
    }))
  )
}

export function saveTemplate(payload) {
  const d = db()
  if (payload.id) {
    const idx = d.commentTemplates.findIndex((t) => t.id === payload.id)
    d.commentTemplates[idx] = { ...d.commentTemplates[idx], ...payload }
  } else {
    d.commentTemplates.push({ ...payload, id: uid(d.commentTemplates), useCount: 0 })
  }
  save(d)
  return respond(true)
}

export function deleteTemplate(id) {
  const d = db()
  d.commentTemplates = d.commentTemplates.filter((t) => t.id !== id)
  save(d)
  return respond(true)
}

/* ------------------------------ 激励 ------------------------------ */
export function listPointRules() {
  const d = db()
  return respond(d.pointRules)
}

export function savePointRule(payload) {
  const d = db()
  if (payload.id) {
    const idx = d.pointRules.findIndex((r) => r.id === payload.id)
    d.pointRules[idx] = { ...d.pointRules[idx], ...payload }
  } else {
    d.pointRules.push({ ...payload, id: uid(d.pointRules) })
  }
  save(d)
  return respond(true)
}

export function listPointLogs(params = {}) {
  const d = db()
  const rows = d.pointLogs.slice().sort((a, b) => (a.createdAt < b.createdAt ? 1 : -1))
  return respond(pageOf(rows, { ...params, keys: ['studentName', 'reason', 'type'] }))
}

export function listPrizes(params = {}) {
  const d = db()
  return respond(pageOf(d.prizes, { ...params, keys: ['name'] }))
}

export function savePrize(payload) {
  const d = db()
  if (payload.id) {
    const idx = d.prizes.findIndex((p) => p.id === payload.id)
    d.prizes[idx] = { ...d.prizes[idx], ...payload }
  } else {
    d.prizes.push({ ...payload, id: uid(d.prizes), sold: 0 })
  }
  save(d)
  return respond(true)
}

export function listOrders(params = {}) {
  const d = db()
  const rows = d.orders.map((o) => ({
    ...o,
    statusText: { pending: '待审核', approved: '待领取', delivered: '已领取', rejected: '已驳回' }[o.status],
    pickupName: (d.pickupLocations.find((p) => p.id === o.pickupId) || {}).name
  }))
  return respond(pageOf(rows, { ...params, keys: ['orderNo', 'studentName', 'prizeName'] }))
}

export function handleOrder({ id, pass, remark }) {
  const d = db()
  const order = d.orders.find((o) => o.id === id)
  if (!order || order.status !== 'pending') return Promise.reject(new Error('订单状态已变更'))
  if (pass) {
    const stu = d.students.find((s) => s.id === order.studentId)
    if (stu && stu.points < order.points) return Promise.reject(new Error('学生积分不足，无法通过审核'))
    order.status = 'approved'
    if (stu) {
      grantPoints(d, stu.id, -order.points, '积分兑换', '兑换「' + order.prizeName + '」')
    }
  } else {
    order.status = 'rejected'
  }
  order.remark = remark || ''
  order.handledAt = now(0, new Date().getHours(), new Date().getMinutes())
  save(d)
  return respond(true)
}

export function deliverOrder(id) {
  const d = db()
  const order = d.orders.find((o) => o.id === id)
  if (order && order.status === 'approved') {
    order.status = 'delivered'
    order.handledAt = now(0, new Date().getHours(), new Date().getMinutes())
  }
  save(d)
  return respond(true)
}

export function listPickup() {
  return respond(db().pickupLocations)
}

export function savePickup(payload) {
  const d = db()
  if (payload.id) {
    const idx = d.pickupLocations.findIndex((p) => p.id === payload.id)
    d.pickupLocations[idx] = { ...d.pickupLocations[idx], ...payload }
  } else {
    d.pickupLocations.push({ ...payload, id: uid(d.pickupLocations) })
  }
  save(d)
  return respond(true)
}

/* ------------------------------ 统计 ------------------------------ */
export function getCourseDistribution() {
  const d = db()
  return respond(
    d.courses.map((c) => ({
      name: c.name,
      value: d.works.filter((w) => w.courseId === c.id).length,
      approved: d.works.filter((w) => w.courseId === c.id && w.status === 'approved').length
    }))
  )
}

export function getClassActivity() {
  const d = db()
  return respond(
    d.classes.map((c) => {
      const stuIds = d.students.filter((s) => s.classId === c.id).map((s) => s.id)
      const works = d.works.filter((w) => stuIds.includes(w.studentId))
      const active = new Set(works.map((w) => w.studentId)).size
      return {
        name: c.name,
        studentCount: stuIds.length,
        workCount: works.length,
        activeRate: stuIds.length ? Math.round((active / stuIds.length) * 100) : 0,
        commentCount: d.comments.filter((x) => stuIds.includes(x.studentId)).length
      }
    })
  )
}

export function getTeacherWorkload() {
  const d = db()
  return respond(
    d.teachers.map((t) => {
      const courses = d.courses.filter((c) => c.teacherId === t.id)
      const cc = d.courseClasses.filter((x) => x.teacherId === t.id)
      const works = d.works.filter((w) => courses.some((c) => c.id === w.courseId))
      return {
        name: t.name,
        subject: t.subject,
        courseCount: courses.length,
        classCount: new Set(cc.map((x) => x.classId)).size,
        lessonCount: cc.reduce((s, x) => s + x.finished, 0),
        auditCount: works.filter((w) => w.status !== 'pending').length,
        commentCount: d.comments.filter((c) => c.teacherId === t.id).length
      }
    })
  )
}

export function getStatsSummary() {
  const d = db()
  const works = d.works
  return respond({
    totalWorks: works.length,
    approved: works.filter((w) => w.status === 'approved').length,
    pending: works.filter((w) => w.status === 'pending').length,
    rejected: works.filter((w) => w.status === 'rejected').length,
    totalComments: d.comments.length,
    avgScore: Math.round(works.filter((w) => w.score).reduce((s, w) => s + w.score, 0) / Math.max(works.filter((w) => w.score).length, 1)),
    totalPoints: d.students.reduce((s, x) => s + x.points, 0),
    exchangePoints: d.pointLogs.filter((l) => l.change < 0).reduce((s, l) => s + Math.abs(l.change), 0),
    weekWorks: works.filter((w) => w.submitAt >= now(7)).length
  })
}

/* ------------------------------ 系统 ------------------------------ */
export function listUsers(params = {}) {
  const d = db()
  return respond(pageOf(d.users, { ...params, keys: ['username', 'name', 'roleName'] }))
}

export function saveUser(payload) {
  const d = db()
  if (payload.id) {
    const idx = d.users.findIndex((u) => u.id === payload.id)
    d.users[idx] = { ...d.users[idx], ...payload }
  } else {
    const role = d.roles.find((r) => r.code === payload.roleCode) || {}
    d.users.push({
      id: uid(d.users), username: payload.username, name: payload.name,
      roleCode: payload.roleCode, roleName: role.name, schoolId: payload.schoolId || null,
      phone: payload.phone, status: 1, lastLogin: '—'
    })
  }
  save(d)
  return respond(true)
}

export function deleteUser(id) {
  const d = db()
  const user = d.users.find((u) => u.id === id)
  if (user && user.username === 'admin') return Promise.reject(new Error('超级管理员账号不可删除'))
  d.users = d.users.filter((u) => u.id !== id)
  save(d)
  return respond(true)
}

export function listRoles() {
  const d = db()
  return respond(
    d.roles.map((r) => ({
      ...r,
      userCount: d.users.filter((u) => u.roleCode === r.code).length
    }))
  )
}

export function saveRole(payload) {
  const d = db()
  const idx = d.roles.findIndex((r) => r.id === payload.id)
  if (idx >= 0) d.roles[idx] = { ...d.roles[idx], ...payload }
  else d.roles.push({ ...payload, id: uid(d.roles) })
  save(d)
  return respond(true)
}

export function getPermTree() {
  const d = db()
  const roots = d.perms.filter((p) => p.parentId === 0)
  return respond(
    roots.map((r) => ({
      ...r,
      children: d.perms.filter((p) => p.parentId === r.id)
    }))
  )
}

export function listDicts() {
  return respond(db().dicts)
}

export function saveDict(payload) {
  const d = db()
  if (payload.id) {
    const idx = d.dicts.findIndex((x) => x.id === payload.id)
    d.dicts[idx] = { ...d.dicts[idx], ...payload, items: payload.items || d.dicts[idx].items }
  } else {
    d.dicts.push({ ...payload, id: uid(d.dicts), items: payload.items || [], status: 1 })
  }
  save(d)
  return respond(true)
}

export function deleteDict(id) {
  const d = db()
  d.dicts = d.dicts.filter((x) => x.id !== id)
  save(d)
  return respond(true)
}

export function listOpLogs(params = {}) {
  const d = db()
  return respond(
    pageOf(
      d.opLogs.slice().reverse(),
      { ...params, keys: ['username', 'module', 'action'] }
    )
  )
}

export function listLoginLogs(params = {}) {
  const d = db()
  return respond(
    pageOf(d.loginLogs.slice().reverse(), { ...params, keys: ['username', 'ip', 'message'] })
  )
}

export function listBindLogs(params = {}) {
  const d = db()
  return respond(pageOf(d.bindLogs.slice().reverse(), { ...params, keys: ['studentName', 'studentNo', 'phone'] }))
}

export function resetDemoData() {
  resetDb()
  return respond(true)
}

/* ------------------------------ 小程序 / H5 ------------------------------ */
export function getTeacherHome(teacherId) {
  const d = db()
  const cc = d.courseClasses.filter((x) => x.teacherId === teacherId)
  const classIds = [...new Set(cc.map((x) => x.classId))]
  const courses = d.courses.filter((c) => c.teacherId === teacherId || cc.some((x) => x.courseId === c.id))
  const works = d.works.filter((w) => courses.some((c) => c.id === w.courseId))
  return respond({
    teacher: d.teachers.find((t) => t.id === teacherId) || d.teachers[0],
    stats: {
      classCount: classIds.length,
      studentCount: d.students.filter((s) => classIds.includes(s.classId)).length,
      pending: works.filter((w) => w.status === 'pending').length,
      works: works.length
    },
    classes: d.classes.filter((c) => classIds.includes(c.id)).map((c) => ({
      ...c, studentCount: d.students.filter((s) => s.classId === c.id).length,
      courseNames: courses.filter((x) => x.classIds.includes(c.id)).map((x) => x.name).join('、')
    })),
    courses: courses.map((c) => ({
      ...c,
      classNames: c.classIds.map((id) => classLabel(d, id)).join('、'),
      finished: (d.courseClasses.find((x) => x.courseId === c.id) || {}).finished || 0
    })),
    pendingWorks: works.filter((w) => w.status === 'pending').slice(0, 5)
  })
}

export function getTeacherWorks(teacherId) {
  const d = db()
  const courses = d.courses.filter((c) => c.teacherId === teacherId)
  const cc = d.courseClasses.filter((x) => x.teacherId === teacherId)
  const classIds = [...new Set(cc.map((x) => x.classId))]
  return respond(
    d.works
      .filter((w) => courses.some((c) => c.id === w.courseId) || classIds.includes(w.classId))
      .map((w) => ({
        ...w,
        courseName: (d.courses.find((c) => c.id === w.courseId) || {}).name,
        className: classLabel(d, w.classId),
        commentCount: d.comments.filter((c) => c.workId === w.id).length
      }))
      .sort((a, b) => (a.submitAt < b.submitAt ? 1 : -1))
  )
}

export function submitWork({ studentId, courseId, title, type, desc, cover }) {
  const d = db()
  const stu = d.students.find((s) => s.id === Number(studentId))
  if (!stu) return Promise.reject(new Error('学生不存在'))
  const work = {
    id: uid(d.works), studentId: stu.id, studentName: stu.name, classId: stu.classId,
    courseId: Number(courseId), lessonId: null, title, type: type || 'image',
    cover: cover || '', desc: desc || '', submitAt: now(0, new Date().getHours(), new Date().getMinutes()),
    status: 'pending', score: 0, auditRemark: '', auditedBy: '', auditedAt: '', points: 0, likeCount: 0
  }
  d.works.push(work)
  save(d)
  return respond(work)
}

export function getParentHome(studentNo) {
  const d = db()
  const stu = d.students.find((s) => s.no === studentNo)
  if (!stu) return Promise.reject(new Error('未找到该学号对应的学生，请核对后重试'))
  const works = d.works.filter((w) => w.studentId === stu.id).map((w) => ({
    ...w,
    courseName: (d.courses.find((c) => c.id === w.courseId) || {}).name,
    comments: d.comments.filter((c) => c.workId === w.id)
  }))
  const logs = d.pointLogs.filter((l) => l.studentId === stu.id).slice(-8).reverse()
  const orders = d.orders.filter((o) => o.studentId === stu.id)
  const courses = d.courses
    .filter((c) => c.classIds.includes(stu.classId))
    .map((c) => {
      const cc = d.courseClasses.find((x) => x.courseId === c.id && x.classId === stu.classId)
      return {
        ...c,
        finished: cc ? cc.finished : 0,
        classNames: classLabel(d, stu.classId),
        teacherName: (d.teachers.find((t) => t.id === c.teacherId) || {}).name
      }
    })
  return respond({
    student: { ...stu, className: classLabel(d, stu.classId), schoolName: (d.schools.find((x) => x.id === stu.schoolId) || {}).name },
    works,
    logs,
    orders,
    courses,
    prizes: d.prizes.filter((p) => p.status === 1),
    stats: {
      works: works.length,
      approved: works.filter((w) => w.status === 'approved').length,
      comments: works.reduce((s, w) => s + w.comments.length, 0)
    }
  })
}

export function redeem({ studentId, prizeId, pickupId }) {
  const d = db()
  const stu = d.students.find((s) => s.id === Number(studentId))
  const prize = d.prizes.find((p) => p.id === Number(prizeId))
  if (!stu || !prize) return Promise.reject(new Error('数据不存在'))
  if (stu.points < prize.points) return Promise.reject(new Error('积分不足，继续提交作品可获得更多积分'))
  if (prize.stock <= 0) return Promise.reject(new Error('该奖品库存不足'))
  prize.stock -= 1
  d.orders.push({
    id: uid(d.orders), orderNo: 'EX' + Date.now(),
    studentId: stu.id, studentName: stu.name,
    prizeId: prize.id, prizeName: prize.name, points: prize.points,
    pickupId: Number(pickupId) || 1, status: 'pending', remark: '',
    createdAt: now(0, new Date().getHours(), new Date().getMinutes()), handledAt: ''
  })
  save(d)
  return respond({ balance: stu.points })
}

export function parentBind({ studentNo, studentName, phone }) {
  const d = db()
  const stu = d.students.find((s) => s.no === studentNo && s.name === studentName)
  if (!stu) return Promise.reject(new Error('学号与姓名不匹配，请核对后重试'))
  stu.bindStatus = '已绑定'
  d.bindLogs.push({
    id: uid(d.bindLogs), studentId: stu.id, studentName: stu.name, studentNo: stu.no,
    guardian: stu.guardian, phone: phone || stu.phone, openid: 'oWx' + Date.now(),
    status: '成功', createdAt: now(0, new Date().getHours(), new Date().getMinutes())
  })
  save(d)
  return respond({ studentId: stu.id })
}

export function getClassesOptions() {
  const d = db()
  return respond(d.classes.map((c) => ({ label: c.name, value: c.id, schoolId: c.schoolId })))
}
