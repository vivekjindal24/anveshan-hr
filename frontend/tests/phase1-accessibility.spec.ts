import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';

const employee = {
  id: 1,
  publicId: 'employee-public-1',
  employeeCode: 'HR-001',
  firstName: 'Aarav',
  lastName: 'Sharma',
  email: 'aarav@example.test',
  status: 'ACTIVE',
  basicSalary: 1200000,
  dateOfJoining: '2026-01-15'
};

async function mockHrmsApi(page: Page) {
  await page.route('**/api/**', async (route) => {
    const url = new URL(route.request().url());
    const path = url.pathname;
    let response: unknown = {};

    if (path === '/api/auth/session') {
      response = {
        username: 'hr',
        fullName: 'HR Admin',
        tenantId: 'DEFAULT',
        roles: ['ROLE_HR'],
        permissions: []
      };
    } else if (path === '/api/employees') {
      response = { content: [employee], totalElements: 1 };
    } else if (path === '/api/v1/employees/employee-public-1') {
      response = employee;
    } else if (path === '/api/v1/employees/employee-public-1/job-history'
      || path === '/api/v1/employees/employee-public-1/compensation'
      || path === '/api/v1/positions'
      || path === '/api/v1/job-profiles') {
      response = [];
    } else if (path === '/api/v1/offers') {
      response = {
        content: [{
          id: 'offer-public-1',
          candidateName: 'Aarav Sharma',
          candidateEmail: 'aarav@example.test',
          offeredCtc: 1200000,
          currency: 'INR',
          joiningDate: '2026-12-15',
          status: 'PENDING_APPROVAL'
        }],
        totalElements: 1
      };
    } else if (path === '/api/v1/onboarding/cases') {
      response = {
        content: [{
          id: 'case-public-1',
          employeeId: employee.id,
          startDate: '2026-12-15',
          targetCompletionDate: '2026-12-20',
          taskCount: 1,
          completedTaskCount: 0,
          status: 'IN_PROGRESS'
        }],
        totalElements: 1
      };
    } else if (path === '/api/v1/onboarding/cases/case-public-1') {
      response = {
        id: 'case-public-1',
        employeeId: employee.id,
        startDate: '2026-12-15',
        targetCompletionDate: '2026-12-20',
        taskCount: 1,
        completedTaskCount: 0,
        status: 'IN_PROGRESS',
        tasks: [{
          id: 'task-public-1',
          title: 'Collect identity documents',
          status: 'PENDING',
          dueDate: '2026-12-15'
        }]
      };
    } else if (path === '/api/v1/document-templates') {
      response = [{
        id: 'template-public-1',
        templateKey: 'OFFER_LETTER',
        name: 'Offer letter',
        version: 1,
        status: 'PUBLISHED',
        effectiveFrom: '2026-01-01'
      }];
    } else if (path === '/api/v1/documents') {
      response = {
        content: [{
          id: 'document-public-1',
          documentType: 'OFFER_LETTER',
          originalName: 'offer-letter.pdf',
          employeeId: employee.id,
          status: 'GENERATED',
          issuedOn: '2026-12-01',
          verificationUrl: '/api/v1/public/verify/verification-token'
        }],
        totalElements: 1
      };
    } else if (path === '/api/v1/public/esign/accessibility-token') {
      response = {
        envelopeId: 'envelope-public-1',
        status: 'SENT',
        recipientName: 'Aarav Sharma',
        documentType: 'OFFER_LETTER',
        documentName: 'offer-letter.pdf',
        consentText: 'I agree to sign this document electronically.',
        requiresOtp: true,
        otpExpiresAt: '2026-12-02T10:00:00'
      };
    }

    await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(response) });
  });
}

async function expectAccessible(page: Page) {
  const results = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'])
    .analyze();
  expect(results.violations.map(({ id, impact, description, nodes }) => ({
    id,
    impact,
    description,
    elements: nodes.map(({ target, failureSummary }) => ({ target, failureSummary }))
  }))).toEqual([]);
}

test.beforeEach(async ({ page }) => {
  await mockHrmsApi(page);
});

test('offers page meets WCAG 2.1 AA automated checks', async ({ page }) => {
  await page.goto('/offers');
  await expect(page.getByRole('heading', { name: 'Offers', exact: true })).toBeVisible();
  await expectAccessible(page);
});

test('onboarding case page meets WCAG 2.1 AA automated checks', async ({ page }) => {
  await page.goto('/onboarding?id=case-public-1');
  await expect(page.getByRole('heading', { name: 'Onboarding', exact: true })).toBeVisible();
  await expect(page.getByText('Collect identity documents')).toBeVisible();
  await expectAccessible(page);
});

test('documents page meets WCAG 2.1 AA automated checks', async ({ page }) => {
  await page.goto('/documents');
  await expect(page.getByRole('heading', { name: 'Documents', exact: true })).toBeVisible();
  await expectAccessible(page);
});

test('employee profile meets WCAG 2.1 AA automated checks', async ({ page }) => {
  await page.goto('/employees');
  await expect(page.getByRole('heading', { name: 'Employees', exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'View', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Aarav Sharma', exact: true })).toBeVisible();
  await expectAccessible(page);
});

test('public signing page meets WCAG 2.1 AA automated checks', async ({ page }) => {
  await page.goto('/sign/accessibility-token');
  await expect(page.getByRole('heading', { name: 'Review and sign', exact: true })).toBeVisible();
  await expectAccessible(page);
});

test('documents page provides keyboard access to the main content', async ({ page }) => {
  await page.goto('/documents');
  await expect(page.getByRole('heading', { name: 'Documents', exact: true })).toBeVisible();
  await page.keyboard.press('Tab');
  const skipLink = page.getByRole('link', { name: 'Skip to content' });
  await expect(skipLink).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(page.locator('#main-content')).toBeFocused();
});
