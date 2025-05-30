import { useEffect, useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Pencil } from "lucide-react";
import useAboutStore from "@/store/aboutStore";
 
const EditAbout = () => {
  const { aboutData, loading, error, fetchAboutData, updateAboutData } = useAboutStore();
  const [title, setTitle] = useState("");
  const [aboutText, setAboutText] = useState("");
  const [imageUrl, setImageUrl] = useState("");
  const [message, setMessage] = useState("");
  const [isError, setIsError] = useState(false);
  const [isEditing, setIsEditing] = useState(false);
  const [initialData, setInitialData] = useState({ title: "", description: "", imageUrl: "" });
 
  useEffect(() => {
    fetchAboutData();
  }, [fetchAboutData]);
 
  useEffect(() => {
    if (aboutData) {
      setTitle(aboutData.title || "");
      setAboutText(aboutData.description || "");
      setImageUrl(aboutData.imageUrl || "");
      setInitialData({
        title: aboutData.title || "",
        description: aboutData.description || "",
        imageUrl: aboutData.imageUrl || "",
      });
    }
  }, [aboutData]);
 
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
    setMessage("");
    setIsError(false);
 
    const data = {
      title,
      description: aboutText,
      imageUrl,
    };
 
    try {
      await updateAboutData(data);
      setInitialData({ title, description: aboutText, imageUrl });
      setIsEditing(false);
      setMessage("About Us updated successfully.");
      setIsError(false);
    } catch (error) {
      setMessage("Failed to update About Us.");
      setIsError(true);
      console.error("Error updating About Us:", error);
    }
  };
 
  if (loading) {
    return (
      <Card className="shadow-md">
        <CardContent className="p-6">
          <p className="text-center text-gray-500">Loading...</p>
        </CardContent>
      </Card>
    );
  }
 
  if (error) {
    return (
      <Card className="shadow-md">
        <CardContent className="p-6">
          <p className="text-center text-red-500">{error}</p>
        </CardContent>
      </Card>
    );
  }
 
  return (
    <Card className="shadow-md relative h-[520px] overflow-y-auto scrollbar-hide">
      <CardHeader className="flex flex-row justify-between items-start">
        <CardTitle>About Us</CardTitle>
        {!isEditing && (
          <Button
            variant="ghost"
            size="icon"
            onClick={() => setIsEditing(true)}
            className="absolute top-4 right-4 hover:bg-chair-primary/10"
          >
            <Pencil className="h-5 w-5 text-chair-primary" />
          </Button>
        )}
      </CardHeader>
 
      {!isEditing ? (
        <CardContent className="space-y-6">
          {aboutData?.title && (
            <h2 className="text-2xl font-semibold text-chair-primary">{aboutData.title}</h2>
          )}
          {aboutData?.description && (
            <p className="text-gray-600 whitespace-pre-line">{aboutData.description}</p>
          )}
          {aboutData?.imageUrl && (
            <div className="mt-4">
              <img
                src={aboutData.imageUrl}
                alt="About Us"
                className="max-w-full h-auto rounded-lg shadow-md"
                style={{ maxHeight: "400px" }}
              />
            </div>
          )}
        </CardContent>
      ) : (
        <>
          <CardContent className="space-y-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Title</label>
              <input
                type="text"
                className="w-full border border-gray-300 p-2 rounded focus:ring-chair-primary focus:border-chair-primary"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="Enter title"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Description</label>
              <textarea
                className="w-full h-40 border border-gray-300 p-2 rounded focus:ring-chair-primary focus:border-chair-primary"
                value={aboutText}
                onChange={(e) => setAboutText(e.target.value)}
                placeholder="Enter description"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Image URL</label>
              <input
                type="text"
                className="w-full border border-gray-300 p-2 rounded focus:ring-chair-primary focus:border-chair-primary"
                value={imageUrl}
                onChange={(e) => setImageUrl(e.target.value)}
                placeholder="Enter image URL"
              />
            </div>
          </CardContent>
          <div className="flex justify-end space-x-3 p-4 border-t">
            <Button
              variant="outline"
              onClick={() => {
                setTitle(initialData.title);
                setAboutText(initialData.description);
                setImageUrl(initialData.imageUrl);
                setIsEditing(false);
              }}
            >
              Cancel
            </Button>
            <Button
              onClick={handleSaveAbout}
              className="bg-chair-primary text-white hover:bg-chair-primary/90"
            >
              Save Changes
            </Button>
          </div>
        </>
      )}
 
      {message && (
        <div className={`p-4 text-center ${isError ? "text-red-600" : "text-green-600"}`}>
          {message}
        </div>
      )}
    </Card>
  );
};
 
export default EditAbout;