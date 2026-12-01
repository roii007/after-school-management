/**
 * 演示数据层
 * ---------------------------------------------------------------
 * 与 Spring Boot 服务端保持同一套资源模型（字段名一一对应），
 * 浏览器本地持久化到 localStorage，便于静态站点独立演示。
 * 切换 api/index.js 中的 USE_MOCK=false 即可对接真实后端。
 */
const DB_KEY = 'asc_db_v1'

let randState = 20240918
function rnd() {
  randState = (randState * 1103515245 + 12345) & 0x7fffffff
  return randState / 0x7fffffff
}
function pick(arr) {
  return arr[Math.floor(rnd() * arr.length)]
}
function pad(n) {
  return n < 10 ? '0' + n : '' + n
}
export function uid(list) {
  return list.reduce((m, x) => Math.max(m, Number(x.id) || 0), 0) + 1
}
export function now(offsetDays = 0, hour = 9, minute = 30) {
  const d = new Date(Date.now() - offsetDays * 86400000)
  return (
    d.getFullYear() +
    '-' +
    pad(d.getMonth() + 1) +
    '-' +
    pad(d.getDate()) +
    ' ' +
    pad(hour) +
    ':' +
    pad(minute)
  )
}
export function img(prompt, size = 'landscape_4_3') {
  return (
    'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=' +
    encodeURIComponent(prompt) +
    '&image_size=' +
    size
  )
}

const NAMES = [
  '陈子涵', '林一一', '周雨桐', '黄嘉睿', '吴思远', '徐若曦', '郑浩然', '何欣妍',
  '孙铭泽', '马诗琪', '朱俊熙', '胡可欣', '郭子轩', '罗梓萱', '梁书豪', '宋雨泽',
  '谢安琪', '唐一诺', '许嘉宜', '邓宇航', '冯乐心', '韩宇辰', '曹睿彤', '彭子墨',
  '曾梓涵', '肖亦然', '田佳宁', '董皓轩', '袁梦琪', '潘思源', '蒋雨辰', '蔡语汐',
  '余play', '杜若溪', '叶承泽', '程一凡'
]
const FIXED_NAMES = NAMES.map((n) => (n === '余play' ? '余知远' : n))

const GUARDIANS = ['陈先生', '林女士', '周先生', '黄女士', '吴先生', '徐女士', '郑先生', '何女士']

function buildSeed() {
  randState = 20240918
  const schools = [
    { id: 1, name: '阳光第一小学', code: 'SCH001', address: '广州市天河区阳光路 18 号' },
    { id: 2, name: '实验初级中学', code: 'SCH002', address: '广州市越秀区育才路 66 号' }
  ]

  const teachers = [
    { id: 1, name: '张倩', gender: '女', subject: '语文', phone: '138****2211', title: '小学高级', courseIds: [], status: 1 },
    { id: 2, name: '李文博', gender: '男', subject: '数学', phone: '139****3302', title: '小学一级', courseIds: [], status: 1 },
    { id: 3, name: '王雅静', gender: '女', subject: '美术', phone: '137****8845', title: '小学一级', courseIds: [], status: 1 },
    { id: 4, name: '陈皓', gender: '男', subject: '体育', phone: '136****5521', title: '小学高级', courseIds: [], status: 1 },
    { id: 5, name: '刘思远', gender: '男', subject: '信息技术', phone: '135****7788', title: '中学一级', courseIds: [], status: 1 },
    { id: 6, name: '赵敏', gender: '女', subject: '音乐', phone: '133****9012', title: '小学一级', courseIds: [], status: 1 },
    { id: 7, name: '孙悦', gender: '女', subject: '书法', phone: '188****4456', title: '外聘教师', courseIds: [], status: 1 },
    { id: 8, name: '周航', gender: '男', subject: '科学', phone: '189****6633', title: '中学二级', courseIds: [], status: 1 }
  ]

  const classes = [
    { id: 1, schoolId: 1, grade: '三年级', name: '三年级1班', headTeacherId: 1, room: 'A201', studentCount: 0, status: 1 },
    { id: 2, schoolId: 1, grade: '三年级', name: '三年级2班', headTeacherId: 2, room: 'A202', studentCount: 0, status: 1 },
    { id: 3, schoolId: 1, grade: '四年级', name: '四年级1班', headTeacherId: 3, room: 'B301', studentCount: 0, status: 1 },
    { id: 4, schoolId: 1, grade: '五年级', name: '五年级3班', headTeacherId: 4, room: 'B405', studentCount: 0, status: 1 },
    { id: 5, schoolId: 2, grade: '初一', name: '初一2班', headTeacherId: 5, room: 'C102', studentCount: 0, status: 1 },
    { id: 6, schoolId: 2, grade: '初一', name: '初一5班', headTeacherId: 6, room: 'C105', studentCount: 0, status: 1 }
  ]

  const courses = [
    {
      id: 1, code: 'C2024001', name: '创意编程 · Scratch', category: '科技素养', teacherId: 5,
      totalLesson: 16, classIds: [3, 4], status: '开课中', term: '2024-2025 学年第一学期',
      intro: '以 Scratch 图形化编程为载体，完成动画、游戏与交互作品，培养计算思维与数字化表达能力。',
      cover: img('colorful scratch coding classroom for primary school children, laptops, bright modern classroom, photograph', 'landscape_4_3')
    },
    {
      id: 2, code: 'C2024002', name: '少儿机器人', category: '科技素养', teacherId: 8,
      totalLesson: 16, classIds: [5], status: '开课中', term: '2024-2025 学年第一学期',
      intro: '从机械结构搭建到传感器巡线，完成智能小车项目，体验工程实践完整流程。',
      cover: img('children building small robots on a desk, robotics kit, bright classroom, photograph', 'landscape_4_3')
    },
    {
      id: 3, code: 'C2024003', name: '硬笔书法', category: '艺术审美', teacherId: 7,
      totalLesson: 16, classIds: [1, 2], status: '开课中', term: '2024-2025 学年第一学期',
      intro: '从基本笔画到间架结构，结合经典碑帖临写，提升书写规范与审美素养。',
      cover: img('chinese calligraphy practice paper brush ink close up, warm light, photograph', 'landscape_4_3')
    },
    {
      id: 4, code: 'C2024004', name: '校园足球', category: '体育健康', teacherId: 4,
      totalLesson: 16, classIds: [3, 5], status: '开课中', term: '2024-2025 学年第一学期',
      intro: '以游戏化训练为主线，掌握传接球、颠球与小组配合，培养团队协作与运动习惯。',
      cover: img('primary school students playing soccer on green field, sunny day, photograph', 'landscape_4_3')
    },
    {
      id: 5, code: 'C2024005', name: '童声合唱', category: '艺术审美', teacherId: 6,
      totalLesson: 16, classIds: [2, 6], status: '开课中', term: '2024-2025 学年第一学期',
      intro: '气息、音准与多声部配合训练，完成学期汇报演出曲目。',
      cover: img('children choir singing in school hall, stage lights, photograph', 'landscape_4_3')
    },
    {
      id: 6, code: 'C2024006', name: '科学小实验', category: '科技素养', teacherId: 8,
      totalLesson: 16, classIds: [1, 4, 6], status: '开课中', term: '2024-2025 学年第一学期',
      intro: '围绕力学、光学、化学现象设计 16 个安全小实验，记录观察并形成实验报告作品。',
      cover: img('kids doing safe science experiment with volcano model, lab classroom, photograph', 'landscape_4_3')
    },
    {
      id: 7, code: 'C2024007', name: 'Python 进阶社团', category: '科技素养', teacherId: 5,
      totalLesson: 16, classIds: [6], status: '已结课', term: '2023-2024 学年第二学期',
      intro: '面向已有图形化编程基础的学生，完成数据可视化与小型网站项目。',
      cover: img('teenagers coding python on laptops in classroom, code on screen, photograph', 'landscape_4_3')
    }
  ]

  // 课程-班级
  const courseClasses = []
  let ccId = 1
  courses.forEach((c) => {
    c.classIds.forEach((cid) => {
      courseClasses.push({
        id: ccId++,
        courseId: c.id,
        classId: cid,
        teacherId: c.teacherId,
        lessonTotal: c.totalLesson,
        finished: c.status === '已结课' ? 16 : 6,
        weekday: pick(['周一', '周二', '周三', '周四', '周五']),
        timeRange: pick(['15:40-16:25', '16:30-17:15']),
        startDate: '2024-09-09',
        endDate: '2025-01-10',
        status: c.status === '已结课' ? '已结课' : '进行中'
      })
    })
  })

  // 课时计划
  const lessonTitles = ['课程导入与规则', '基础技能训练', '案例拆解', '分组实践', '阶段展示', '难点突破',
    '综合练习', '作品初稿', '互评与改进', '成果打磨', '模拟展演', '个别辅导', '终稿完成', '作品提交',
    '点评反馈', '学期总结']
  const lessons = []
  let lessonId = 1
  courseClasses.forEach((cc) => {
    for (let i = 1; i <= cc.lessonTotal; i++) {
      lessons.push({
        id: lessonId++,
        courseId: cc.courseId,
        classId: cc.classId,
        courseClassId: cc.id,
        lessonNo: i,
        title: '第' + i + '节 · ' + lessonTitles[i - 1],
        planDate: '2024-' + (i <= 8 ? '10' : '11') + '-' + pad(((i * 3) % 27) + 1),
        duration: 45,
        objective: '完成本节技能目标并进行课堂过程性记录',
        status: i <= cc.finished ? '已完成' : '未开始'
      })
    }
  })

  // 学生
  const students = []
  const classOf = [1, 1, 1, 2, 2, 2, 3, 3, 3, 4, 4, 4, 5, 5, 5, 6, 6, 6]
  FIXED_NAMES.forEach((name, i) => {
    const classId = classOf[i % classOf.length]
    const cls = classes.find((c) => c.id === classId)
    const bound = i % 5 !== 0
    students.push({
      id: i + 1,
      no: '2024' + pad(1000 + i + 1),
      name,
      gender: i % 2 === 0 ? '女' : '男',
      classId,
      schoolId: cls.schoolId,
      guardian: GUARDIANS[i % GUARDIANS.length],
      phone: '1' + (3 + (i % 6)) + Math.floor(rnd() * 900000000 + 100000000),
      bindStatus: bound ? '已绑定' : '未绑定',
      points: Math.floor(rnd() * 260 + 20),
      status: 1,
      createdAt: now(120 - i, 8, 30)
    })
    cls.studentCount++
  })

  // 作品
  const workSeeds = [
    { courseId: 1, title: '我的第一个动画作品', type: 'image', prompt: 'colorful scratch coding project screenshot on laptop screen, cartoon cat animation, vibrant', desc: '使用 Scratch 完成角色移动与对话广播，实现三段式小动画。' },
    { courseId: 1, title: '打地鼠小游戏', type: 'video', prompt: 'kid playing whack a mole game on laptop, screen recording preview, bright desk', desc: '变量记录得分，随机数控制地鼠出现位置，加入倒计时结束条件。' },
    { courseId: 1, title: '迷宫探险交互作品', type: 'image', prompt: 'pixel maze game screenshot, simple colorful maze on computer screen', desc: '通过键盘事件控制角色移动，碰到墙壁回到起点。' },
    { courseId: 2, title: '智能巡线小车', type: 'video', prompt: 'line following robot car on black tape track, school classroom, photograph', desc: '完成小车搭建与红外传感器调试，实现黑线循迹。' },
    { courseId: 3, title: '静夜思 · 硬笔临写', type: 'image', prompt: 'chinese calligraphy handwriting poem on rice paper, neat pen writing, close up', desc: '按田字格结构完成《静夜思》全诗临写。' },
    { courseId: 3, title: '常用偏旁部首练习', type: 'image', prompt: 'chinese handwriting practice sheets with strokes, desk, top view', desc: '完成 12 个高频偏旁的规范书写。' },
    { courseId: 4, title: '颠球训练记录', type: 'video', prompt: 'boy juggling soccer ball on school playground, sunset, photograph', desc: '连续颠球由 8 个提升到 23 个，记录训练过程。' },
    { courseId: 5, title: '合唱《萤火虫》排练片段', type: 'video', prompt: 'children choir rehearsal in music room, piano, warm light, photograph', desc: '二声部配合练习，注意气息与音准统一。' },
    { courseId: 6, title: '小苏打火山喷发实验', type: 'image', prompt: 'volcano science experiment with baking soda and vinegar, kids observing, classroom', desc: '记录材料、步骤与现象，得出酸碱反应产生气体的结论。' },
    { courseId: 6, title: '光的折射观察日记', type: 'image', prompt: 'glass of water with pencil refraction experiment, notebook, photograph', desc: '通过水杯观察铅笔"折断"现象并绘制示意图。' },
    { courseId: 7, title: '班级成绩数据可视化', type: 'image', prompt: 'python matplotlib chart on laptop screen, data visualization, colorful bars', desc: '使用 pandas 读取数据并用 matplotlib 绘制柱状图。' },
    { courseId: 1, title: '接苹果小游戏', type: 'image', prompt: 'simple fruit catching game on computer screen, cartoon apples, colorful', desc: '加入克隆体与碰撞检测，完成得分与失败判定。' }
  ]

  const works = []
  const statusPool = ['approved', 'approved', 'approved', 'pending', 'pending', 'rejected', 'approved', 'pending']
  workSeeds.forEach((ws, i) => {
    const course = courses.find((c) => c.id === ws.courseId)
    const candidates = students.filter((s) => course.classIds.includes(s.classId))
    const stu = candidates[i % candidates.length]
    const status = statusPool[i % statusPool.length]
    const scoreMap = { approved: 92, rejected: 0, pending: 0 }
    works.push({
      id: i + 1,
      studentId: stu.id,
      studentName: stu.name,
      classId: stu.classId,
      courseId: ws.courseId,
      lessonId: null,
      title: ws.title,
      type: ws.type,
      cover: img(ws.prompt, ws.type === 'video' ? 'landscape_16_9' : 'landscape_4_3'),
      desc: ws.desc,
      submitAt: now(i + 1, 16, 20),
      status,
      score: scoreMap[status] - (i % 4),
      auditRemark: status === 'rejected' ? '作品画面较暗，请补充创作说明后重新提交' : status === 'approved' ? '作品完整，表达清晰' : '',
      auditedBy: status === 'pending' ? '' : '王雅静',
      auditedAt: status === 'pending' ? '' : now(i + 1, 17, 10),
      points: status === 'approved' ? 10 : 0,
      likeCount: Math.floor(rnd() * 40 + 5)
    })
  })
  // 新增待审核
  works.push({
    id: works.length + 1, studentId: students[6].id, studentName: students[6].name, classId: students[6].classId,
    courseId: 1, lessonId: null, title: '小猫走迷宫（第三版）', type: 'image',
    cover: img('scratch maze game on laptop screen, cute cat sprite, classroom desk', 'landscape_4_3'),
    desc: '在上一版基础上增加了关卡切换与音效。', submitAt: now(0, 8, 40), status: 'pending',
    score: 0, auditRemark: '', auditedBy: '', auditedAt: '', points: 0, likeCount: 6
  })
  works.push({
    id: works.length + 1, studentId: students[12].id, studentName: students[12].name, classId: students[12].classId,
    courseId: 4, lessonId: null, title: '小组传接球配合', type: 'video',
    cover: img('two students passing soccer ball, school playground, action shot, photograph', 'landscape_16_9'),
    desc: '小组三人连续传接 30 次不落地。', submitAt: now(0, 15, 12), status: 'pending',
    score: 0, auditRemark: '', auditedBy: '', auditedAt: '', points: 0, likeCount: 3
  })

  // 点评
  const commentTexts = [
    { level: 'A', text: '作品完成度很高，逻辑结构清晰，尤其是广播事件的运用很到位，建议尝试增加更多交互反馈。' },
    { level: 'B', text: '整体思路正确，角色移动略显生硬，可以在循环中加入等待时间让动画更自然。' },
    { level: 'A', text: '书写规范、结构匀称，笔画起收有力度，继续保持每日练习。' },
    { level: 'B', text: '实验步骤记录完整，现象描述可以更具体，补充观察时间和用量会更好。' },
    { level: 'C', text: '已完成基本要求，注意作品命名规范，下次提交前补充创作说明。' }
  ]
  const comments = []
  let commentId = 1
  works.filter((w) => w.status === 'approved').slice(0, 8).forEach((w, i) => {
    const c = commentTexts[i % commentTexts.length]
    const course = courses.find((x) => x.id === w.courseId)
    comments.push({
      id: commentId++,
      workId: w.id,
      workTitle: w.title,
      studentId: w.studentId,
      studentName: w.studentName,
      teacherId: course.teacherId,
      teacherName: teachers.find((t) => t.id === course.teacherId).name,
      level: c.level,
      content: c.text,
      score: c.level === 'A' ? 15 : c.level === 'B' ? 10 : 5,
      createdAt: w.auditedAt || now(3, 10, 0)
    })
  })

  // 积分规则
  const pointRules = [
    { id: 1, name: '作品审核通过', event: 'WORK_APPROVED', points: 10, period: '每次', enabled: 1, remark: '作品审核通过后自动发放' },
    { id: 2, name: '教师点评 A 级', event: 'COMMENT_A', points: 15, period: '每次', enabled: 1, remark: '点评等级为 A 时叠加发放' },
    { id: 3, name: '教师点评 B 级', event: 'COMMENT_B', points: 10, period: '每次', enabled: 1, remark: '' },
    { id: 4, name: '教师点评 C 级', event: 'COMMENT_C', points: 5, period: '每次', enabled: 1, remark: '' },
    { id: 5, name: '连续两课时提交', event: 'WORK_STREAK', points: 5, period: '每日一次', enabled: 1, remark: '同一课程连续两节课提交作品' },
    { id: 6, name: '作品被驳回', event: 'WORK_REJECTED', points: -2, period: '每次', enabled: 0, remark: '默认关闭，避免打击积极性' }
  ]

  const prizes = [
    { id: 1, name: '精美文具套装', points: 120, stock: 20, sold: 6, status: 1, image: img('stationery gift set on desk, pens notebooks ruler, product photo, white background', 'square') },
    { id: 2, name: '科普图书一册', points: 200, stock: 15, sold: 4, status: 1, image: img('science books for children stacked on table, colorful covers, product photo', 'square') },
    { id: 3, name: '定制帆布袋', points: 260, stock: 8, sold: 3, status: 1, image: img('canvas tote bag with school logo, product photo, clean background', 'square') },
    { id: 4, name: '课后服务体验券', points: 300, stock: 10, sold: 1, status: 1, image: img('printed coupon ticket on wood table, school activity, product photo', 'square') },
    { id: 5, name: '荣誉证书 + 徽章', points: 150, stock: 30, sold: 9, status: 1, image: img('honor certificate and golden badge on desk, product photo', 'square') },
    { id: 6, name: '运动水杯', points: 220, stock: 0, sold: 12, status: 0, image: img('sports water bottle on gym floor, product photo', 'square') }
  ]

  const pickupLocations = [
    { id: 1, name: '少先队活动室', address: '阳光第一小学 教学楼 A 座 101', contact: '张老师', phone: '020-8888****', status: 1 },
    { id: 2, name: '图书馆一楼服务台', address: '阳光第一小学 图书馆 1F', contact: '李老师', phone: '020-8888****', status: 1 },
    { id: 3, name: '体育馆器材室', address: '实验初级中学 体育馆 B1', contact: '陈老师', phone: '020-6666****', status: 1 }
  ]

  const orders = []
  const orderStatus = ['pending', 'approved', 'delivered', 'pending', 'approved', 'delivered', 'rejected', 'pending']
  orderStatus.forEach((st, i) => {
    const stu = students[i * 3 % students.length]
    const prize = prizes[i % prizes.length]
    orders.push({
      id: i + 1,
      orderNo: 'EX' + now(i + 1).replace(/[-: ]/g, '').slice(0, 12) + pad(i + 1),
      studentId: stu.id,
      studentName: stu.name,
      prizeId: prize.id,
      prizeName: prize.name,
      points: prize.points,
      pickupId: (i % 3) + 1,
      status: st,
      remark: st === 'rejected' ? '积分不足，请继续完成作品' : '',
      createdAt: now(i + 2, 12, 30),
      handledAt: st === 'pending' ? '' : now(i + 1, 15, 0)
    })
  })

  // 积分流水
  const pointLogs = []
  let plId = 1
  students.slice(0, 18).forEach((s, i) => {
    pointLogs.push({
      id: plId++, studentId: s.id, studentName: s.name, change: 10,
      type: '作品审核通过', reason: '作品《' + workSeeds[i % workSeeds.length].title + '》审核通过',
      balance: s.points + 10, createdAt: now(i + 2, 17, 20), operator: '系统'
    })
    if (i % 3 === 0) {
      pointLogs.push({
        id: plId++, studentId: s.id, studentName: s.name, change: 15,
        type: '教师点评 A 级', reason: '教师点评等级 A，额外奖励',
        balance: s.points + 25, createdAt: now(i + 1, 18, 0), operator: '系统'
      })
    }
    if (i % 5 === 0) {
      pointLogs.push({
        id: plId++, studentId: s.id, studentName: s.name, change: -120,
        type: '积分兑换', reason: '兑换「精美文具套装」',
        balance: Math.max(s.points - 120, 0), createdAt: now(i, 12, 40), operator: '系统'
      })
    }
  })

  // 系统域
  const users = [
    { id: 1, username: 'admin', name: '系统管理员', roleCode: 'admin', roleName: '超级管理员', schoolId: null, phone: '138****0001', status: 1, lastLogin: now(0, 8, 12) },
    { id: 2, username: 'jiaowu', name: '林教务', roleCode: 'academic', roleName: '教务管理员', schoolId: 1, phone: '138****0002', status: 1, lastLogin: now(1, 9, 5) },
    { id: 3, username: 'teacher01', name: '张倩', roleCode: 'teacher', roleName: '教师', schoolId: 1, phone: '138****2211', status: 1, lastLogin: now(0, 16, 40) },
    { id: 4, username: 'teacher02', name: '刘思远', roleCode: 'teacher', roleName: '教师', schoolId: 2, phone: '135****7788', status: 1, lastLogin: now(2, 15, 20) },
    { id: 5, username: 'parent01', name: '陈先生', roleCode: 'parent', roleName: '家长', schoolId: 1, phone: '137****6688', status: 1, lastLogin: now(0, 20, 10) },
    { id: 6, username: 'auditor', name: '王雅静', roleCode: 'auditor', roleName: '内容审核员', schoolId: 1, phone: '137****8845', status: 1, lastLogin: now(3, 10, 0) },
    { id: 7, username: 'admin2', name: '实验中学管理员', roleCode: 'admin', roleName: '超级管理员', schoolId: 2, phone: '138****0003', status: 0, lastLogin: now(30, 11, 0) }
  ]

  const perms = [
    { id: 1, parentId: 0, name: '系统管理', code: 'system', type: 'menu' },
    { id: 2, parentId: 1, name: '用户管理', code: 'system:user:list', type: 'menu' },
    { id: 3, parentId: 1, name: '角色权限', code: 'system:role:list', type: 'menu' },
    { id: 4, parentId: 1, name: '数据字典', code: 'system:dict:list', type: 'menu' },
    { id: 5, parentId: 1, name: '操作日志', code: 'system:log:list', type: 'menu' },
    { id: 10, parentId: 0, name: '学籍管理', code: 'student', type: 'menu' },
    { id: 11, parentId: 10, name: '学生管理', code: 'student:list', type: 'menu' },
    { id: 12, parentId: 10, name: '班级管理', code: 'class:list', type: 'menu' },
    { id: 13, parentId: 10, name: '批量导入', code: 'student:import', type: 'button' },
    { id: 14, parentId: 10, name: '调班', code: 'student:transfer', type: 'button' },
    { id: 20, parentId: 0, name: '教务管理', code: 'academic', type: 'menu' },
    { id: 21, parentId: 20, name: '课程管理', code: 'course:list', type: 'menu' },
    { id: 22, parentId: 20, name: '课时计划', code: 'lesson:list', type: 'menu' },
    { id: 23, parentId: 20, name: '教师管理', code: 'teacher:list', type: 'menu' },
    { id: 30, parentId: 0, name: '内容管理', code: 'content', type: 'menu' },
    { id: 31, parentId: 30, name: '作品审核', code: 'work:audit', type: 'menu' },
    { id: 32, parentId: 30, name: '作品点评', code: 'comment:list', type: 'menu' },
    { id: 33, parentId: 30, name: '点评模板', code: 'template:list', type: 'menu' },
    { id: 40, parentId: 0, name: '激励管理', code: 'reward', type: 'menu' },
    { id: 41, parentId: 40, name: '积分规则', code: 'point:rule', type: 'menu' },
    { id: 42, parentId: 40, name: '奖品管理', code: 'prize:list', type: 'menu' },
    { id: 43, parentId: 40, name: '兑换订单', code: 'order:audit', type: 'menu' },
    { id: 50, parentId: 0, name: '数据统计', code: 'stat', type: 'menu' },
    { id: 51, parentId: 50, name: '统计报表', code: 'stat:view', type: 'menu' },
    { id: 52, parentId: 50, name: '数据导出', code: 'stat:export', type: 'button' }
  ]

  const roles = [
    { id: 1, name: '超级管理员', code: 'admin', description: '拥有全部菜单与数据权限', permIds: perms.map((p) => p.id), userCount: 2, status: 1 },
    { id: 2, name: '教务管理员', code: 'academic', description: '负责学籍、教务、统计，不可管理系统权限', userCount: 1, status: 1, permIds: [10, 11, 12, 13, 14, 20, 21, 22, 23, 30, 31, 32, 33, 50, 51, 52] },
    { id: 3, name: '教师', code: 'teacher', description: '仅可见本人任教班级数据，可上传与点评作品', userCount: 2, status: 1, permIds: [20, 21, 22, 30, 31, 32] },
    { id: 4, name: '内容审核员', code: 'auditor', description: '负责作品审核与点评复核', userCount: 1, status: 1, permIds: [30, 31, 32, 33] },
    { id: 5, name: '家长', code: 'parent', description: '小程序端查看孩子作品、点评与积分', userCount: 1, status: 1, permIds: [] }
  ]

  const dicts = [
    { id: 1, code: 'course_category', name: '课程类别', status: 1, items: [
      { label: '科技素养', value: 'tech', sort: 1 }, { label: '艺术审美', value: 'art', sort: 2 },
      { label: '体育健康', value: 'sport', sort: 3 }, { label: '人文阅读', value: 'read', sort: 4 }
    ] },
    { id: 2, code: 'work_type', name: '作品类型', status: 1, items: [
      { label: '图片', value: 'image', sort: 1 }, { label: '视频', value: 'video', sort: 2 }
    ] },
    { id: 3, code: 'audit_status', name: '审核状态', status: 1, items: [
      { label: '待审核', value: 'pending', sort: 1 }, { label: '已通过', value: 'approved', sort: 2 }, { label: '已驳回', value: 'rejected', sort: 3 }
    ] },
    { id: 4, code: 'comment_level', name: '点评等级', status: 1, items: [
      { label: 'A · 优秀', value: 'A', sort: 1 }, { label: 'B · 良好', value: 'B', sort: 2 }, { label: 'C · 合格', value: 'C', sort: 3 }
    ] },
    { id: 5, code: 'order_status', name: '兑换状态', status: 1, items: [
      { label: '待审核', value: 'pending', sort: 1 }, { label: '已通过', value: 'approved', sort: 2 },
      { label: '已领取', value: 'delivered', sort: 3 }, { label: '已驳回', value: 'rejected', sort: 4 }
    ] }
  ]

  const commentTemplates = [
    { id: 1, name: '编程作品 · 优秀', level: 'A', courseCategory: '科技素养', content: '逻辑清晰、交互完整，能主动运用变量与广播实现功能，建议继续尝试模块化设计。', useCount: 18 },
    { id: 2, name: '编程作品 · 待改进', level: 'B', courseCategory: '科技素养', content: '功能基本实现，部分逻辑存在重复代码，建议使用循环与自定义积木优化。', useCount: 12 },
    { id: 3, name: '书法作品 · 优秀', level: 'A', courseCategory: '艺术审美', content: '笔画规范、结构匀称，章法完整，继续保持每日临写习惯。', useCount: 9 },
    { id: 4, name: '实验记录 · 合格', level: 'C', courseCategory: '科技素养', content: '实验现象记录完整，但缺少变量控制说明，请补充对照实验设计。', useCount: 6 },
    { id: 5, name: '体育训练 · 良好', level: 'B', courseCategory: '体育健康', content: '动作要领掌握较好，注意重心控制与节奏，循序渐进增加训练量。', useCount: 4 }
  ]

  const opLogs = []
  const ops = [
    ['admin', '作品审核', '通过作品《我的第一个动画作品》', 'POST /api/works/1/audit'],
    ['jiaowu', '学生管理', '批量导入三年级学生 18 条', 'POST /api/students/import'],
    ['teacher01', '作品点评', '点评作品《静夜思 · 硬笔临写》', 'POST /api/comments'],
    ['admin', '角色权限', '更新角色「教务管理员」权限', 'PUT /api/roles/2'],
    ['auditor', '作品审核', '驳回作品《迷宫探险交互作品》', 'POST /api/works/3/audit'],
    ['jiaowu', '课程管理', '新增课程「科学小实验」', 'POST /api/courses'],
    ['parent01', '积分兑换', '提交兑换申请：精美文具套装', 'POST /api/orders']
  ]
  ops.forEach((o, i) => {
    opLogs.push({
      id: i + 1, username: o[0], module: o[1], action: o[2], uri: o[3],
      ip: '10.12.3.' + (20 + i), cost: 20 + i * 7, status: 1, createdAt: now(i, 9 + i, 12)
    })
  })

  const loginLogs = []
  const loginUsers = ['admin', 'teacher01', 'parent01', 'jiaowu', 'auditor', 'teacher02', 'admin']
  loginUsers.forEach((u, i) => {
    loginLogs.push({
      id: i + 1, username: u, ip: '10.12.3.' + (30 + i), device: i % 2 === 0 ? 'Chrome / Windows' : '微信小程序 / iOS',
      location: '广东省广州市', status: i === 5 ? 0 : 1,
      message: i === 5 ? '密码错误' : '登录成功', createdAt: now(i, 7 + i, 20)
    })
  })

  const bindLogs = []
  students.filter((s) => s.bindStatus === '已绑定').slice(0, 10).forEach((s, i) => {
    bindLogs.push({
      id: i + 1, studentId: s.id, studentName: s.name, studentNo: s.no,
      guardian: s.guardian, phone: s.phone, openid: 'oWx' + (100000 + i * 37),
      status: '成功', createdAt: now(20 - i, 20, 10)
    })
  })

  teachers.forEach((t) => {
    t.courseIds = courses.filter((c) => c.teacherId === t.id).map((c) => c.id)
  })

  return {
    version: 1,
    schools,
    teachers,
    classes,
    students,
    courses,
    courseClasses,
    lessons,
    works,
    comments,
    pointRules,
    pointLogs,
    prizes,
    pickupLocations,
    orders,
    users,
    roles,
    perms,
    dicts,
    commentTemplates,
    opLogs,
    loginLogs,
    bindLogs,
    settings: { currentSchoolId: 0, term: '2024-2025 学年第一学期' }
  }
}

export function loadDb() {
  try {
    const raw = localStorage.getItem(DB_KEY)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (parsed && parsed.version === 1) return parsed
    }
  } catch (e) {
    /* ignore */
  }
  const db = buildSeed()
  persist(db)
  return db
}

export function persist(db) {
  try {
    localStorage.setItem(DB_KEY, JSON.stringify(db))
  } catch (e) {
    /* ignore quota */
  }
}

export function resetDb() {
  localStorage.removeItem(DB_KEY)
  return loadDb()
}
