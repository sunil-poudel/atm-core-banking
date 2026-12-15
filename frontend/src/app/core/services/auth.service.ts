import { Injectable, signal, computed } from '@angular/core';
import { UserSession } from '../models/banking.models';

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  readonly currentUser = signal<UserSession>({
    userId: 1,
    username: 'teller.john',
    role: 'ROLE_TELLER',
    branchId: 1,
  });

  readonly availableUsers: UserSession[] = [
    { userId: 1, username: 'teller.john', role: 'ROLE_TELLER', branchId: 1 },
    { userId: 2, username: 'checker.mary', role: 'ROLE_CHECKER', branchId: 1 },
    { userId: 3, username: 'ops.admin', role: 'ROLE_OPERATIONS', branchId: 1 },
    { userId: 4, username: 'fin.controller', role: 'ROLE_FINANCE', branchId: 1 },
    { userId: 5, username: 'audit.sarah', role: 'ROLE_AUDITOR', branchId: 1 },
    { userId: 6, username: 'comp.officer', role: 'ROLE_COMPLIANCE', branchId: 1 },
    { userId: 7, username: 'cust.alice', role: 'ROLE_CUSTOMER', customerNumber: 'CUST-1001' },
  ];

  readonly currentRole = computed(() => this.currentUser().role);
  readonly currentUsername = computed(() => this.currentUser().username);
  readonly isAuthenticated = computed(() => this.currentUser() !== null);

  switchUser(username: string): void {
    const user = this.availableUsers.find((u) => u.username === username);
    if (user) {
      this.currentUser.set(user);
    }
  }

  hasRole(role: string): boolean {
    return this.currentRole() === role;
  }
}
