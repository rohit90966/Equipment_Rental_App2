import React, { createContext, useContext, useEffect, useState } from 'react';
import { eraseCookie, getCookie, setCookie } from '../utils/cookie';

const THEME_COOKIE_NAME = 'terra_theme';

const ThemeCookieContext = createContext(null);

export const ThemeCookieProvider = ({ children }) => {
  // Theme state: 'light', 'dark', or 'system'
  const [theme, setTheme] = useState(() => {
    const saved = getCookie(THEME_COOKIE_NAME);
    return saved || 'light';
  });

  useEffect(() => {
    const root = document.documentElement;
    if (theme === 'dark') {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
  }, [theme]);

  // Read: get raw cookie value
  const getStoredThemeCookie = () => {
    return getCookie(THEME_COOKIE_NAME);
  };

  // Update: write to browser cookie and update state
  const updateTheme = (newTheme) => {
    setTheme(newTheme);
    setCookie(THEME_COOKIE_NAME, newTheme, 60); // 60 days
  };

  // Reset: remove browser cookie and return to default 'light'
  const resetThemeCookie = () => {
    eraseCookie(THEME_COOKIE_NAME);
    setTheme('light');
  };

  return (
    <ThemeCookieContext.Provider
      value={{
        theme,
        updateTheme,
        resetThemeCookie,
        getStoredThemeCookie,
        isDark: theme === 'dark',
      }}
    >
      {children}
    </ThemeCookieContext.Provider>
  );
};

export const useThemeCookie = () => {
  const context = useContext(ThemeCookieContext);
  if (!context) {
    throw new Error('useThemeCookie must be used within a ThemeCookieProvider');
  }
  return context;
};
