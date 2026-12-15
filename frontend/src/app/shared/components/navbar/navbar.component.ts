import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { ThemeService } from '../../../core/services/theme.service';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive, FormsModule],
  template: `
    <header class="navbar" role="banner">
      <div class="navbar-brand">
        <a routerLink="/" class="logo">
          <span class="logo-icon">🏦</span>
          <span class="logo-text">ATM Core Banking</span>
        </a>
      </div>

      <nav class="navbar-nav" role="navigation" aria-label="Main Navigation">
        <a routerLink="/teller" routerLinkActive="active" class="nav-link"> 🏛️ Branch / Teller </a>
        <a routerLink="/admin" routerLinkActive="active" class="nav-link">
          ⚙️ Back-Office / Admin
        </a>
        <a routerLink="/portal" routerLinkActive="active" class="nav-link"> 👤 Customer Portal </a>
      </nav>

      <div class="navbar-actions">
        <!-- Persona / Role Selector -->
        <div class="persona-selector">
          <label for="persona-select" class="sr-only">Switch User Persona</label>
          <select
            id="persona-select"
            [ngModel]="authService.currentUsername()"
            (ngModelChange)="authService.switchUser($event)"
            class="persona-dropdown"
          >
            @for (user of authService.availableUsers; track user.username) {
              <option [value]="user.username">
                {{ user.username }} ({{ user.role.replace('ROLE_', '') }})
              </option>
            }
          </select>
        </div>

        <!-- Theme Toggle -->
        <button
          type="button"
          class="theme-toggle-btn"
          (click)="themeService.toggleTheme()"
          [attr.aria-label]="
            themeService.currentTheme() === 'dark'
              ? 'Switch to Light Theme'
              : 'Switch to Dark Theme'
          "
          title="Toggle Light / Dark Theme"
        >
          @if (themeService.currentTheme() === 'dark') {
            ☀️ Light
          } @else {
            🌙 Dark
          }
        </button>
      </div>
    </header>
  `,
  styles: [
    `
      .navbar {
        display: flex;
        align-items: center;
        justify-content: space-between;
        padding: 0.75rem 1.5rem;
        background-color: var(--cbs-surface);
        border-bottom: 1px solid var(--cbs-border);
        box-shadow: var(--cbs-shadow);
        position: sticky;
        top: 0;
        z-index: 100;
      }

      .navbar-brand .logo {
        display: flex;
        align-items: center;
        gap: 0.5rem;
        font-size: 1.125rem;
        font-weight: 700;
        color: var(--cbs-primary-500);
        text-decoration: none;
      }

      .navbar-nav {
        display: flex;
        align-items: center;
        gap: 1rem;
      }

      .nav-link {
        padding: 0.5rem 0.875rem;
        border-radius: 0.375rem;
        text-decoration: none;
        font-weight: 500;
        font-size: 0.875rem;
        color: var(--cbs-text-secondary);
        transition: all 0.15s ease;

        &:hover {
          background-color: var(--cbs-surface-variant);
          color: var(--cbs-text-primary);
        }

        &.active {
          background-color: var(--cbs-primary-100);
          color: var(--cbs-primary-500);
          font-weight: 600;
        }
      }

      .navbar-actions {
        display: flex;
        align-items: center;
        gap: 0.75rem;
      }

      .persona-dropdown {
        padding: 0.375rem 0.625rem;
        font-size: 0.8125rem;
        border-radius: 0.375rem;
        border: 1px solid var(--cbs-border);
        background-color: var(--cbs-surface-variant);
        color: var(--cbs-text-primary);
        font-family: inherit;
        cursor: pointer;
      }

      .theme-toggle-btn {
        padding: 0.375rem 0.75rem;
        font-size: 0.8125rem;
        font-weight: 600;
        border-radius: 0.375rem;
        border: 1px solid var(--cbs-border);
        background-color: var(--cbs-surface-variant);
        color: var(--cbs-text-primary);
        cursor: pointer;
        display: inline-flex;
        align-items: center;
        gap: 0.375rem;
        transition: all 0.15s ease;

        &:hover {
          background-color: var(--cbs-border);
        }
      }

      .sr-only {
        position: absolute;
        width: 1px;
        height: 1px;
        padding: 0;
        margin: -1px;
        overflow: hidden;
        clip: rect(0, 0, 0, 0);
        border: 0;
      }
    `,
  ],
})
export class NavbarComponent {
  readonly themeService = inject(ThemeService);
  readonly authService = inject(AuthService);
}
