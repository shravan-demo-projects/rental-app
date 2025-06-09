import { create } from 'zustand';

interface ContactField {
  id: number;
  label: string;
  type: string;
  required: boolean;
  value: string;
}

interface ContactState {
  title: string;
  subtitle: string;
  email: string;
  phone: string;
  address: string;
  customFields: ContactField[];
  setTitle: (title: string) => void;
  setSubtitle: (subtitle: string) => void;
  setEmail: (email: string) => void;
  setPhone: (phone: string) => void;
  setAddress: (address: string) => void;
  setCustomFields: (fields: ContactField[]) => void;
  addCustomField: (field: ContactField) => void;
  removeCustomField: (id: number) => void;
  updateCustomField: (id: number, field: Partial<ContactField>) => void;
  resetForm: () => void;
}

const useContactStore = create<ContactState>((set) => ({
  title: '',
  subtitle: '',
  email: '',
  phone: '',
  address: '',
  customFields: [],
  
  setTitle: (title) => set({ title }),
  setSubtitle: (subtitle) => set({ subtitle }),
  setEmail: (email) => set({ email }),
  setPhone: (phone) => set({ phone }),
  setAddress: (address) => set({ address }),
  setCustomFields: (customFields) => set({ customFields }),
  
  addCustomField: (field) => 
    set((state) => ({ 
      customFields: [...state.customFields, field] 
    })),
    
  removeCustomField: (id) =>
    set((state) => ({
      customFields: state.customFields.filter((field) => field.id !== id)
    })),
    
  updateCustomField: (id, updatedField) =>
    set((state) => ({
      customFields: state.customFields.map((field) =>
        field.id === id ? { ...field, ...updatedField } : field
      )
    })),
    
  resetForm: () => set({
    title: '',
    subtitle: '',
    email: '',
    phone: '',
    address: '',
    customFields: []
  })
}));

export default useContactStore; 