import * as mock from './mock'
import * as http from './http'

// 默认走真实后端；VITE_USE_MOCK=true 时切回本地 Mock，便于静态演示
const api = import.meta.env.VITE_USE_MOCK === 'true' ? mock : http

export const login = api.login
export const logout = api.logout
export const getSession = api.getSession
export const getDashboard = api.getDashboard

export const listStudents = api.listStudents
export const saveStudent = api.saveStudent
export const deleteStudent = api.deleteStudent
export const importStudents = api.importStudents
export const transferStudents = api.transferStudents

export const listClasses = api.listClasses
export const saveClass = api.saveClass
export const deleteClass = api.deleteClass

export const listTeachers = api.listTeachers
export const saveTeacher = api.saveTeacher
export const deleteTeacher = api.deleteTeacher

export const listCourses = api.listCourses
export const saveCourse = api.saveCourse
export const deleteCourse = api.deleteCourse
export const listCourseClasses = api.listCourseClasses
export const listLessons = api.listLessons
export const saveLesson = api.saveLesson

export const listWorks = api.listWorks
export const getWork = api.getWork
export const auditWork = api.auditWork
export const listComments = api.listComments
export const createComment = api.createComment
export const deleteComment = api.deleteComment
export const listTemplates = api.listTemplates
export const saveTemplate = api.saveTemplate
export const deleteTemplate = api.deleteTemplate

export const listPointRules = api.listPointRules
export const savePointRule = api.savePointRule
export const listPointLogs = api.listPointLogs
export const listPrizes = api.listPrizes
export const savePrize = api.savePrize
export const listOrders = api.listOrders
export const handleOrder = api.handleOrder
export const deliverOrder = api.deliverOrder
export const listPickup = api.listPickup
export const savePickup = api.savePickup

export const getCourseDistribution = api.getCourseDistribution
export const getClassActivity = api.getClassActivity
export const getTeacherWorkload = api.getTeacherWorkload
export const getStatsSummary = api.getStatsSummary

export const listUsers = api.listUsers
export const saveUser = api.saveUser
export const deleteUser = api.deleteUser
export const listRoles = api.listRoles
export const saveRole = api.saveRole
export const getPermTree = api.getPermTree
export const listDicts = api.listDicts
export const saveDict = api.saveDict
export const deleteDict = api.deleteDict
export const listOpLogs = api.listOpLogs
export const listLoginLogs = api.listLoginLogs
export const listBindLogs = api.listBindLogs
export const resetDemoData = api.resetDemoData

export const getTeacherHome = api.getTeacherHome
export const getTeacherWorks = api.getTeacherWorks
export const submitWork = api.submitWork
export const getParentHome = api.getParentHome
export const redeem = api.redeem
export const parentBind = api.parentBind
export const getClassesOptions = api.getClassesOptions
