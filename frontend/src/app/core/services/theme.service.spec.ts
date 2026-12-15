import { describe, it, expect, beforeEach } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { ThemeService } from './theme.service';

describe('ThemeService', () => {
  let service: ThemeService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ThemeService);
  });

  it('should initialize with light or dark theme', () => {
    expect(['light', 'dark']).toContain(service.currentTheme());
  });

  it('should toggle theme cleanly between light and dark', () => {
    const initial = service.currentTheme();
    service.toggleTheme();
    const next = service.currentTheme();
    expect(next).not.toBe(initial);

    service.toggleTheme();
    expect(service.currentTheme()).toBe(initial);
  });
});
