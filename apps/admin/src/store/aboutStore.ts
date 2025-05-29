import { create } from 'zustand';

interface AboutStore {
  aboutData: {
    title: string;
    description: string;
    imageUrl: string;
  } | null;
  loading: boolean;
  error: string | null;
  fetchAboutData: () => Promise<void>;
  updateAboutData: (data: {
    title: string;
    description: string;
    imageUrl: string;
  }) => Promise<void>;
}

const API_BASE_URL = 'http://localhost:8080';

const useAboutStore = create<AboutStore>((set) => ({
  aboutData: null,
  loading: false,
  error: null,

  fetchAboutData: async () => {
    set({ loading: true, error: null });
    try {
      const response = await fetch(`${API_BASE_URL}/user/about-us`);
      if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`);
      }
      const data = await response.json();
      console.log("about data ------->",data);
      set({ aboutData: data[0], loading: false });
    } catch (error) {
      console.error('Error fetching about data:', error);
      set({ error: "Failed to fetch about data", loading: false });
    }
  },

  updateAboutData: async (data) => {
    set({ loading: true, error: null });
    try {
      const response = await fetch(`${API_BASE_URL}/admin/about-us`, {
        method: "PUT",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify(data),
      });
    
      if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`);
      }

      // Check if response is JSON or text
      const contentType = response.headers.get("content-type");
      let responseData;
      
      if (contentType && contentType.includes("application/json")) {
        responseData = await response.json();
        set({ aboutData: responseData, loading: false });
      } else {
        // Handle text response
        const textResponse = await response.text();
        console.log("response text ------->", textResponse);
        // Update the store with the new data since backend doesn't return updated object
        set({ aboutData: data, loading: false });
      }
    } catch (error) {
      console.error('Error updating about data:', error);
      set({ error: "Failed to update about data", loading: false });
      throw error;
    }
  },
}));
export default useAboutStore;
