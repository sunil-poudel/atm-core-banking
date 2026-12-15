import { Routes } from '@angular/router';
import { HomeComponent } from './home/home.component';
import { TellerShellComponent } from './branch/teller-shell.component';
import { ShiftDeskComponent } from './branch/shift/shift-desk.component';
import { Customer360Component } from './branch/customers/customer-360.component';
import { CashDeskComponent } from './branch/cash-desk/cash-desk.component';
import { AccountWizardComponent } from './branch/accounts/account-wizard.component';
import { CheckerInboxComponent } from './branch/approvals/checker-inbox.component';
import { AdminShellComponent } from './admin/admin-shell.component';
import { EodMonitorComponent } from './admin/eod/eod-monitor.component';
import { GlExplorerComponent } from './admin/gl/gl-explorer.component';
import { FinancialReportsComponent } from './admin/reports/financial-reports.component';
import { ReconWorkbenchComponent } from './admin/reconciliation/recon-workbench.component';
import { AmlCasesComponent } from './admin/aml/aml-cases.component';
import { CustomerShellComponent } from './customer/customer-shell.component';
import { CustomerDashboardComponent } from './customer/dashboard/customer-dashboard.component';
import { StatementsComponent } from './customer/statements/statements.component';
import { FundTransfersComponent } from './customer/transfers/fund-transfers.component';
import { TermDepositsComponent } from './customer/deposits/term-deposits.component';
import { StandingInstructionsComponent } from './customer/standing-instructions/standing-instructions.component';
import { DevOutboxComponent } from './customer/outbox/dev-outbox.component';

export const routes: Routes = [
  { path: '', component: HomeComponent, pathMatch: 'full' },
  {
    path: 'teller',
    component: TellerShellComponent,
    children: [
      { path: '', redirectTo: 'shift', pathMatch: 'full' },
      { path: 'shift', component: ShiftDeskComponent },
      { path: 'customers', component: Customer360Component },
      { path: 'cash-desk', component: CashDeskComponent },
      { path: 'accounts/open', component: AccountWizardComponent },
      { path: 'approvals', component: CheckerInboxComponent },
    ],
  },
  {
    path: 'admin',
    component: AdminShellComponent,
    children: [
      { path: '', redirectTo: 'eod', pathMatch: 'full' },
      { path: 'eod', component: EodMonitorComponent },
      { path: 'gl', component: GlExplorerComponent },
      { path: 'reports', component: FinancialReportsComponent },
      { path: 'reconciliation', component: ReconWorkbenchComponent },
      { path: 'aml', component: AmlCasesComponent },
    ],
  },
  {
    path: 'portal',
    component: CustomerShellComponent,
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: CustomerDashboardComponent },
      { path: 'statements', component: StatementsComponent },
      { path: 'transfers', component: FundTransfersComponent },
      { path: 'deposits', component: TermDepositsComponent },
      { path: 'standing-instructions', component: StandingInstructionsComponent },
      { path: 'outbox', component: DevOutboxComponent },
    ],
  },
  { path: '**', redirectTo: '' },
];
