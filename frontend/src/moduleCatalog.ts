export type Plan = 'Essential' | 'Growth' | 'Premium';
export type ModuleTag = 'NEW' | 'ADD-ON' | 'AI';

export type WorkspaceModule = {
  slug: string;
  name: string;
  description: string;
  tags: ModuleTag[];
  plans: Plan[];
  area?: string;
  groupSlug: string;
  groupName: string;
};

export type ModuleGroup = {
  slug: string;
  name: string;
  description: string;
  plans: Plan[];
  addOn: boolean;
  modules: WorkspaceModule[];
};

type ModuleEntry = string | [string, ModuleTag[]] | [string, ModuleTag[], string];

const ALL: Plan[] = ['Essential', 'Growth', 'Premium'];
const GROWTH: Plan[] = ['Growth', 'Premium'];
const PREMIUM: Plan[] = ['Premium'];

const AREAS: Record<string, string> = {
  'Employee Database': '/employees',
  'Employee Directory': '/employees',
  'Employee Profile': '/employees',
  'Employee Joining': '/employees',
  'Payroll Processing': '/payroll',
  'Pay Slip': '/ess',
  'Leave Balance': '/ess',
  'Leave Request': '/leave',
  'Leave Approval': '/leave',
  'Holiday Lists': '/leave',
  'Shifts': '/attendance',
  'Attendance Regularization': '/attendance',
  'Overtime': '/attendance',
  'Project Time Sheets': '/attendance',
  'Time Entry': '/attendance',
  'Web Portal': '/ess',
  'Mobile App': '/ess',
  'HR Dashboard': '/',
  'Payroll Reports': '/payroll',
  'Leave Reports': '/leave',
  'Attendance Reports': '/attendance',
  'Onboarding Checklist': '/employee-tools?tool=onboarding',
  'Leave Desk': '/employee-tools?tool=leave',
  'Joining Leave Calculator': '/employee-tools?tool=joining-leave',
  'Gratuity Calculator': '/employee-tools?tool=gratuity',
  'Payroll Tax Policy': '/employee-tools?tool=tax-policy',
  'Leave Policy': '/employee-tools?tool=leave-policy',
  'Work Policy': '/employee-tools?tool=work-policy',
  'Time Tracker': '/employee-tools?tool=time-tracker',
  'Salary Calculator': '/employee-tools?tool=salary-calculator',
  'Employee Exit': '/offboarding',
  'Resignation': '/offboarding',
  'Exit Workflow': '/offboarding?status=PENDING',
  'Clearance': '/offboarding?status=CLEARANCE_IN_PROGRESS',
  'Exit Interview': '/offboarding?status=CLEARANCE_COMPLETE',
  'Alumni Transition': '/offboarding?status=COMPLETED',
  'Exit Checklist': '/offboarding?status=APPROVED',
  'HR Policy QA': '/ai',
  'Leave Assistant': '/ai',
  'Payroll Assistant': '/ai',
  'Attendance Assistant': '/ai',
  'Employee Service Bot': '/ai',
  'NAVOS Agentic Assistant': '/ai',
  'Users': '/modules',
  'Roles': '/modules',
  'Permissions': '/modules',
  'Employee Import': '/employees',
  'Bulk Update': '/employees',
  'Data Export': '/modules'
};

function slugify(value: string): string {
  return value.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
}

function createModule(group: ModuleGroup | { slug: string; name: string }, entry: ModuleEntry, plans: Plan[]): WorkspaceModule {
  const name = Array.isArray(entry) ? entry[0] : entry;
  const tags = Array.isArray(entry) ? entry[1] : [];
  const explicitArea = Array.isArray(entry) && entry.length === 3 ? entry[2] : undefined;
  return {
    slug: `${group.slug}-${slugify(name)}`,
    name,
    description: `${name} capability for the HRMS people operations workspace.`,
    tags,
    plans,
    area: explicitArea || AREAS[name],
    groupSlug: group.slug,
    groupName: group.name
  };
}

function group(
  slug: string,
  name: string,
  description: string,
  plans: Plan[],
  entries: ModuleEntry[],
  addOn = false
): ModuleGroup {
  const result: ModuleGroup = { slug, name, description, plans, addOn, modules: [] };
  result.modules = entries.map((entry) => createModule(result, entry, plans));
  return result;
}

export const moduleGroups: ModuleGroup[] = [
  group('core-hr', 'Core HR', 'Master data, organization structure, and employee records.', ALL, [
    'Employee Database', 'Employee Directory', 'Employee Profile', 'Employee Joining', 'Employee Exit',
    'Employee Transfers', 'Job History', 'Organization Structure', 'Document Management', 'Employee Directory Export'
  ]),
  group('unite-marketplace', 'Unite Marketplace', 'Extend the workspace with connected applications.', GROWTH, [
    'App Marketplace', 'Integrations', 'Partner Apps', 'API Marketplace'
  ]),
  group('payroll', 'Payroll', 'Configure, validate, process, and distribute payroll.', ALL, [
    'Payroll Processing', 'Payroll Configuration', 'Salary Structures', 'Salary Components', 'Payroll Inputs',
    'Payroll Validation', 'Payroll Approval', 'Salary Register', 'Pay Slip', 'Payment File',
    'Bank Reconciliation', 'Reimbursements', 'Statutory Components', 'Payroll Reports'
  ]),
  group('leave-management', 'Leave Management', 'Leave policy, balances, requests, and approvals.', ALL, [
    'Leave Types', 'Leave Balance', 'Leave Request', 'Leave Approval', 'Leave Encashment', 'Holiday Lists'
  ]),
  group('employee-workflows', 'Employee Workflows', 'Automate recurring people processes with approvals.', GROWTH, [
    'Workflow Builder', 'Approval Flows', 'Notifications', 'Delegation', 'Audit Trail'
  ]),
  group('attendance-management', 'Attendance Management', 'Shifts, attendance capture, regularization, and overtime.', GROWTH, [
    'Shifts', 'Shift Allocation', 'Geo Attendance', 'Attendance Regularization', 'Overtime', 'Permissions', 'Attendance Reports'
  ]),
  group('time-sheets', 'Time Sheets', 'Project and client time tracking with approvals.', GROWTH, [
    ['Project Time Sheets', ['NEW']], ['Time Entry', ['NEW']], ['Timesheet Approval', ['NEW']],
    ['Billing Rates', ['NEW']], ['Timesheet Reports', ['NEW']]
  ], true),
  group('self-onboarding', 'Employee Self Onboarding', 'Collect joining information before day one.', ALL, [
    'Self Onboarding', 'Pre-boarding Checklist', 'Document Collection', 'Offer Letter', 'Joining Formalities', 'Background Verification'
  ]),
  group('employee-tools', 'Employee Tools', 'Employee-facing onboarding, leave, policy, time, and compensation calculators.', ALL, [
    'Onboarding Checklist', 'Leave Desk', 'Joining Leave Calculator', 'Gratuity Calculator',
    'Payroll Tax Policy', 'Leave Policy', 'Work Policy', 'Time Tracker', 'Salary Calculator'
  ]),
  group('exit-management', 'Exit Management', 'Structure resignation, clearance, and exit interviews.', GROWTH, [
    'Resignation', 'Exit Workflow', 'Clearance', 'Exit Interview', 'Alumni Transition'
  ]),
  group('employee-portal', 'Employee Portal', 'Web and mobile self-service for every employee.', ALL, [
    'Web Portal', 'Mobile App', 'Profile Update', 'Helpdesk', 'Announcements', 'Polls'
  ]),
  group('automated-checklists', 'Automated Checklists', 'Task templates and assignment for HR operations.', GROWTH, [
    'Checklist Templates', 'Onboarding Checklist', 'Exit Checklist', 'Task Assignment'
  ]),
  group('analytics-reporting', 'Advanced Analytics & Reporting', 'Dashboards, standard reports, and scheduled insights.', GROWTH, [
    'HR Dashboard', 'Payroll Reports', 'Leave Reports', 'Attendance Reports', 'Custom Reports', 'Scheduled Reports'
  ]),
  group('ai-chatbot', 'AI-Powered Chatbot', 'Conversational HR support across common employee journeys.', ALL, [
    ['HR Policy QA', ['AI']], ['Leave Assistant', ['AI']], ['Payroll Assistant', ['AI']],
    ['Attendance Assistant', ['AI']], ['Employee Service Bot', ['AI']], ['NAVOS Agentic Assistant', ['NEW', 'AI']]
  ]),
  group('access-management', 'Access & User Management', 'Users, roles, permissions, and enterprise access controls.', ALL, [
    'Users', 'Roles', 'Permissions', 'SSO', 'Multi-company Access', 'Delegated Access', 'Access Logs'
  ]),
  group('excel-tools', 'Excel Import & Export', 'Bulk data movement and reusable templates.', ALL, [
    'Employee Import', 'Payroll Import', 'Bulk Update', 'Data Export', 'Template Manager'
  ]),
  group('onboarding-support', 'Onboarding Support', 'Implementation, migration, and support plans.', ALL, [
    'Implementation', 'Data Migration', 'Guided Setup', 'Support Plans', 'Training'
  ]),
  group('group-company', 'Group Company Support', 'Manage multiple entities and consolidated reporting.', PREMIUM, [
    'Group Companies', 'Entity Mapping', 'Inter-company Transfers', 'Consolidated Reports'
  ], true),
  group('enterprise-features', 'Enterprise Features', 'Enterprise policy, security, and configuration controls.', PREMIUM, [
    'Multi-entity', 'Advanced Security', 'Custom Fields', 'Enterprise Policies'
  ], true),
  group('geomark', 'GeoMark+', 'Location-aware attendance capture and verification.', GROWTH, [
    'Geo Mark', 'Geofencing', 'Live Location', 'Attendance Proof', 'Device Binding'
  ], true),
  group('visage', 'Visage', 'Identity verification for attendance and access.', GROWTH, [
    'Face Recognition', 'Photo Attendance', 'Liveness Check', 'Identity Verification'
  ], true),
  group('recruit', 'Recruit', 'End-to-end hiring workflows for recruiters and managers.', ALL, [
    'Job Requisitions', 'Candidate Database', 'Resume Parsing', 'Interview Scheduling', 'Offer Management', 'Recruiter Analytics'
  ], true),
  group('manpower-planning', 'Manpower Planning & Budgeting', 'Plan headcount, vacancies, and workforce cost.', GROWTH, [
    ['Manpower Plan', ['NEW']], ['Headcount Budget', ['NEW']], ['Vacancy Plan', ['NEW']],
    ['Cost Forecast', ['NEW']], ['Approval', ['NEW']]
  ]),
  group('expense-management', 'Expense Management', 'Claims, approvals, reimbursements, and policy controls.', GROWTH, [
    'Expense Claim', 'Expense Approval', 'Reimbursement', 'Expense Policy', 'Corporate Cards',
    'Budget Tracking', 'Mileage', 'Expense Reports'
  ], true),
  group('performance-management', 'Performance Management', 'Goals, reviews, appraisals, and calibration.', GROWTH, [
    'Goals', 'Reviews', 'Appraisals', 'Feedback', 'Competency Matrix', 'Calibration', 'Performance Reports'
  ], true),
  group('gps-tracking', 'GPS Live Tracking', 'Real-time field workforce visibility and alerts.', PREMIUM, [
    ['Live Tracking', ['NEW']], ['Route History', ['NEW']], ['Geofence Alerts', ['NEW']], ['Device Tracking', ['NEW']]
  ], true),
  group('alumni-portal', 'Alumni Portal', 'Engage former employees and maintain the alumni network.', ALL, [
    'Alumni Directory', 'Alumni Events', 'Alumni Jobs', 'Community Groups', 'Alumni Communications'
  ], true),
  group('security-compliance', 'Security & Compliance', 'Controls, evidence, retention, and consent management.', ALL, [
    'ISO Controls', 'SOC 2 Evidence', 'GDPR', 'Audit Logs', 'Data Retention', 'Consent Management'
  ]),
  group('statutory-compliance', 'Statutory Compliance', 'Statutory calculations, filings, and compliance reports.', ALL, [
    'Provident Fund', 'ESI', 'TDS', 'Professional Tax', 'Labor Laws', 'Statutory Reports'
  ]),
  group('employee-engagement', 'Employee Engagement', 'Surveys, recognition, rewards, and engagement insights.', GROWTH, [
    'Surveys', 'Recognition', 'Events', 'Rewards', 'Feedback', 'Engagement Analytics'
  ])
];

export const allModules: WorkspaceModule[] = moduleGroups.flatMap((entry) => entry.modules);

export function findModuleBySlug(slug: string | undefined): WorkspaceModule | undefined {
  return allModules.find((entry) => entry.slug === slug);
}

export function findGroupBySlug(slug: string | undefined): ModuleGroup | undefined {
  return moduleGroups.find((entry) => entry.slug === slug);
}

export function moduleCounts() {
  return {
    groups: moduleGroups.length,
    modules: allModules.length,
    new: allModules.filter((entry) => entry.tags.includes('NEW')).length,
    addOns: moduleGroups.filter((entry) => entry.addOn).length,
    ai: allModules.filter((entry) => entry.tags.includes('AI')).length
  };
}
