import { useEffect, useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

const EditAbout = () => {
  const [aboutText, setAboutText] = useState("");
  const [imageUrl, setImageUrl] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [isError, setIsError] = useState(false);
  const [title, setTitle] = useState("");
  const [isEditing, setIsEditing] = useState(false);
  const [editMode, setEditMode] = useState(false);
  const [initialData, setInitialData] = useState({ title: "", description: "", imageUrl: "" });

  useEffect(() => {
    const fetchData = async () => {
      const token = localStorage.getItem("token");
      const url = `${import.meta.env.VITE_API_BASE_URL}/admin/about-us`;

      try {
        const res = await fetch(url, {
          method: "GET",
          headers: {
            Authorization: `Bearer ${token}`,
          },
        });

        if (res.ok) {
          const data = await res.json();
          setTitle(data.title || "");
          setAboutText(data.description || "");
          setImageUrl(data.imageUrl || "");
          setInitialData({
            title: data.title || "",
            description: data.description || "",
            imageUrl: data.imageUrl || "",
          });
        }
      } catch (error) {
        console.error("Error fetching about-us data:", error);
      }
    };

    fetchData();
  }, []);

  // Auto-clear message after 3 seconds
  useEffect(() => {
    if (message) {
      const timer = setTimeout(() => {
        setMessage("");
      }, 3000);

      return () => clearTimeout(timer);
    }
  }, [message]);

  const handleSaveAbout = async () => {
    setLoading(true);
    setMessage("");
    setIsError(false);

    const token = localStorage.getItem("token");
    const data = {
      title,
      description: aboutText,
      imageUrl,
    };

    const url = `${import.meta.env.VITE_API_BASE_URL}/admin/about-us`;
    const headers = {
      "Content-Type": "application/json",
      Authorization: `Bearer ${token}`,
    };

    try {
      const postRes = await fetch(url, {
        method: "POST",
        headers,
        body: JSON.stringify(data),
      });

      if (postRes.ok) {
        setInitialData({ title, description: aboutText, imageUrl });
        setIsEditing(false);
        setMessage("About Us updated successfully.");
        setIsError(false);
        return;
      }

      if (postRes.status === 409) {
        const putRes = await fetch(url, {
          method: "PUT",
          headers,
          body: JSON.stringify(data),
        });

        if (putRes.ok) {
          setInitialData({ title, description: aboutText, imageUrl });
          setIsEditing(false);
          setMessage("About Us updated successfully.");
          setIsError(false);
          return;
        }

        setMessage("Failed to update About Us.");
        setIsError(true);
        console.error("PUT failed with status:", putRes.status);
        return;
      }

      setMessage("Failed to save About Us.");
      setIsError(true);
      console.error("POST failed with status:", postRes.status);
    } catch (error) {
      setMessage("Unexpected error occurred.");
      setIsError(true);
      console.error("Unexpected error:", error);
    } finally {
      setLoading(false);
    }
  };

  return (
    <Card className="shadow-md relative">
      <CardHeader className="flex flex-row justify-between items-start">
        <CardTitle>Edit About Us</CardTitle>
        {!isEditing && (
          <button
            onClick={() => setIsEditing(true)}
            className="absolute top-4 right-4 px-4 py-1 bg-white border border-chair-primary text-chair-primary hover:bg-chair-primary hover:text-white rounded transition"
          >
            {editMode ? "Cancel" : "Edit"}
          </button>
        )}
      </CardHeader>

      {!isEditing ? (
        <CardContent className="space-y-3">
          <h2 className="text-xl font-bold">{title || "N/A"}</h2>
          <p className="whitespace-pre-line">{aboutText || "No description available."}</p>
          <img
            src={imageUrl ? imageUrl : "https://via.placeholder.com/150?text=No+Image"}
            alt="Preview"
            className="max-w-full max-h-64 object-contain rounded"
          />
        </CardContent>
      ) : (
        <>
          <CardContent>
            <input
              type="text"
              className="w-full mb-3 border border-gray-300 p-2 rounded"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Title"
            />
            <textarea
              className="w-full h-40 mb-3 border border-gray-300 p-2 rounded"
              value={aboutText}
              onChange={(e) => setAboutText(e.target.value)}
              placeholder="Description"
            />
            <input
              type="text"
              className="w-full border border-gray-300 p-2 rounded"
              value={imageUrl}
              onChange={(e) => setImageUrl(e.target.value)}
              placeholder="Image URL"
            />
          </CardContent>
          <div className="flex justify-end space-x-3 p-4">
            <button
              disabled={loading}
              onClick={handleSaveAbout}
              className="bg-teal-700 text-white px-6 py-2 rounded hover:bg-teal-800 disabled:opacity-50"
            >
              {loading ? "Saving..." : "Save"}
            </button>
            <button
              onClick={() => {
                setTitle(initialData.title);
                setAboutText(initialData.description);
                setImageUrl(initialData.imageUrl);
                setIsEditing(false);
              }}
              className="px-6 py-2 border border-gray-300 rounded text-gray-700 hover:bg-gray-100"
            >
              Cancel
            </button>
          </div>
        </>
      )}

      {message && (
        <p className={`text-center text-sm font-semibold ${isError ? "text-red-600" : "text-green-600"}`}>
          {message}
        </p>
      )}
    </Card>
  );
};

export default EditAbout;
