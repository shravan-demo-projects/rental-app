import React, { createContext, useContext } from 'react';
import useAboutStore from '@/store/aboutStore';

// Create a context for the store
const StoreContext = createContext<ReturnType<typeof useAboutStore> | null>(null);

export const StoreProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const store = useAboutStore();
  
  return (
    <StoreContext.Provider value={store}>
      {children}
    </StoreContext.Provider>
  );
};

export const useStore = () => {
  const context = useContext(StoreContext);
  if (!context) {
    throw new Error('useStore must be used within a StoreProvider');
  }
  return context;
};
