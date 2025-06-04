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
const token = localStorage.getItem("token");
 
const useAboutStore = create<AboutStore>((set) => ({
  aboutData: null,
  loading: false,
  error: null,
 
  fetchAboutData: async () => {
    set({ loading: true, error: null });
    try {
      const response = await fetch(`${API_BASE_URL}/about-us`);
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

    const headers = {
      "Content-Type": "application/json",
      Authorization: `Bearer ${token}`,
    };

    try {
      // Try POST first
      let response = await fetch(`${API_BASE_URL}/about-us`, {
        method: "POST",
        headers,
        body: JSON.stringify(data),
      });

      // If POST fails (e.g., 404), try PUT
      if (!response.ok) {
        console.warn(`POST failed with status ${response.status}, trying PUT...`);
        response = await fetch(`${API_BASE_URL}/about-us`, {
          method: "PUT",
          headers,
          body: JSON.stringify(data),
        });

        if (!response.ok) {
          throw new Error(`PUT also failed! status: ${response.status}`);
        }
      }

      // Handle response
      const contentType = response.headers.get("content-type");
      let responseData;
      if (contentType && contentType.includes("application/json")) {
        responseData = await response.json();
        set({ aboutData: responseData, loading: false });
      } else {
        const textResponse = await response.text();
        console.log("response text ------->", textResponse);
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