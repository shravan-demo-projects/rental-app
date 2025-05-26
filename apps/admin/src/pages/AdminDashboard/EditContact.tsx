import { useEffect, useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

const PERMANENT_FIELDS = [
  { label: "First Name", type: "text", required: true },
  { label: "Last Name", type: "text", required: true },
  { label: "Email", type: "email", required: true },
  { label: "Phone", type: "number", required: true },
  { label: "Subject", type: "text", required: true },
  { label: "Message", type: "textarea", required: true },
];

const ContactManager = () => {
  const [fields, setFields] = useState([]);
  const [showAddFieldForm, setShowAddFieldForm] = useState(false);
  const [newLabel, setNewLabel] = useState("");
  const [newType, setNewType] = useState("text");
  const [newRequired, setNewRequired] = useState(false);

  const [title, setTitle] = useState("");
  const [subtitle, setSubtitle] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [address, setAddress] = useState("");

  const [editMode, setEditMode] = useState(false);

  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState(null); // { type: "success" | "error", text: string }

  useEffect(() => {
    if (message) {
      const timer = setTimeout(() => {
        setMessage(null);
      }, 5000);
      return () => clearTimeout(timer);
    }
  }, [message]);

  const handleSave = async () => {
    setLoading(true);
    setMessage(null);

    const token = localStorage.getItem("token");

    const allFields = [
      ...PERMANENT_FIELDS.map((field, index) => ({
        label: field.label,
        fieldName: field.label.toLowerCase().replace(/\s+/g, ""),
        inputType: field.type,
        required: field.required,
        displayOrder: index + 1,
      })),
      ...fields.map((field, i) => ({
        label: field.label,
        fieldName: field.label.toLowerCase().replace(/\s+/g, ""),
        inputType: field.type,
        required: field.required ?? false,
        displayOrder: PERMANENT_FIELDS.length + i + 1,
      })),
    ];

    const data = {
      title: title || "Contact Us",
      subtitle: subtitle || "We'd love to hear from you.",
      email: email || "",
      phone: phone || "",
      address: address || "",
      formFields: allFields,
    };

    const url = `${import.meta.env.VITE_API_BASE_URL}/admin/contact-us`;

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
        setMessage({ type: "success", text: "Saved successfully (POST)!" });
        setEditMode(false);
      } else if (postRes.status === 409) {
        const putRes = await fetch(url, {
          method: "PUT",
          headers,
          body: JSON.stringify(data),
        });

        if (putRes.ok) {
          setMessage({ type: "success", text: "Updated successfully (PUT)!" });
          setEditMode(false);
        } else {
          setMessage({ type: "error", text: `PUT failed. Status: ${putRes.status}` });
        }
      } else {
        setMessage({ type: "error", text: `POST failed. Status: ${postRes.status}` });
      }
    } catch (error) {
      console.error("Error during save:", error);
      setMessage({ type: "error", text: "An unexpected error occurred." });
    } finally {
      setLoading(false);
    }
  };

  return (
    <Card className="shadow-md max-w-2xl mx-auto p-4 relative">
      <button
        onClick={() => {
          setEditMode((prev) => !prev);
          setMessage(null);
        }}
        className="absolute top-4 right-4 px-4 py-1 bg-white border border-chair-primary text-chair-primary hover:bg-chair-primary hover:text-white rounded transition"
      >
        {editMode ? "Cancel" : "Edit"}
      </button>

      <CardHeader>
        <CardTitle>Edit Contact Info</CardTitle>
      </CardHeader>
      <CardContent>
        {/* Page Title */}
        <div className="mb-4">
          <label className="block mb-1 font-medium">Page Title:</label>
          {editMode ? (
            <input
              type="text"
              placeholder="title"
              className="w-full border p-2 rounded mb-4"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
            />
          ) : (
            <p>{title || "N/A"}</p>
          )}
        </div>

        {/* Subtitle */}
        <div className="mb-4">
          <label className="block mb-1 font-medium">Subtitle:</label>
          {editMode ? (
            <input
              type="text"
              placeholder="subtitle"
              className="w-full border p-2 rounded mb-4"
              value={subtitle}
              onChange={(e) => setSubtitle(e.target.value)}
            />
          ) : (
            <p>{subtitle || "N/A"}</p>
          )}
        </div>

        {/* Permanent Fields */}
        <h3 className="text-lg font-semibold mb-3 border-b pb-1">Permanent Form Fields</h3>
        {PERMANENT_FIELDS.map((field, index) => (
          <div key={index} className="mb-4">
            <label className="block mb-1 font-medium">
              {field.label} {field.required && <span className="text-red-500">*</span>}
            </label>
            {editMode ? (
              field.type === "textarea" ? (
                <textarea
                  className="w-full border p-2 rounded"
                  disabled
                  placeholder={`(${field.label} - permanent field)`}
                />
              ) : (
                <input
                  type={field.type}
                  className="w-full border p-2 rounded"
                  disabled
                  placeholder={`(${field.label} - permanent field)`}
                />
              )
            ) : (
              <p>(Permanent Field)</p>
            )}
          </div>
        ))}

        {/* Custom Fields */}
        <h3 className="text-lg font-semibold mb-3 border-b pb-1 mt-6">Custom Form Fields</h3>
        {fields.map(({ id, label, type, required, value }) => (
          <div key={id} className="mb-4">
            <label className="block mb-1 font-medium">
              {label} {required && <span className="text-red-500">*</span>}
            </label>
            {editMode ? (
              type === "textarea" ? (
                <textarea
                  required={required}
                  value={value}
                  onChange={(e) =>
                    setFields((fs) =>
                      fs.map((f) => (f.id === id ? { ...f, value: e.target.value } : f))
                    )
                  }
                  className="w-full border p-2 rounded"
                />
              ) : (
                <input
                  type={type}
                  required={required}
                  value={value}
                  onChange={(e) =>
                    setFields((fs) =>
                      fs.map((f) => (f.id === id ? { ...f, value: e.target.value } : f))
                    )
                  }
                  className="w-full border p-2 rounded"
                />
              )
            ) : (
              <p>{value || "N/A"}</p>
            )}

            {editMode && (
              <button
                onClick={() => setFields((fs) => fs.filter((f) => f.id !== id))}
                className="mt-1 px-2 py-1 bg-white border border-chair-primary text-chair-primary hover:bg-chair-primary hover:text-white rounded transition text-sm"
              >
                Delete
              </button>
            )}
          </div>
        ))}

        {/* Add Field Form */}
        {editMode &&
          (showAddFieldForm ? (
            <div className="mb-4 p-4 border rounded bg-gray-50">
              <input
                type="text"
                placeholder="Field Label"
                className="mb-2 w-full border p-2 rounded"
                value={newLabel}
                onChange={(e) => setNewLabel(e.target.value)}
              />
              <select
                className="mb-2 w-full border p-2 rounded"
                value={newType}
                onChange={(e) => setNewType(e.target.value)}
              >
                {["text", "email", "number", "textarea"].map((typeOption) => (
                  <option key={typeOption} value={typeOption}>
                    {typeOption}
                  </option>
                ))}
              </select>
              <label className="inline-flex items-center mb-2">
                <input
                  type="checkbox"
                  checked={newRequired}
                  onChange={(e) => setNewRequired(e.target.checked)}
                  className="mr-2"
                />
                Required
              </label>
              <div className="flex space-x-4">
                <button
                  onClick={() => {
                    if (newLabel.trim()) {
                      setFields((prev) => [
                        ...prev,
                        {
                          id: Date.now(),
                          label: newLabel,
                          type: newType,
                          required: newRequired,
                          value: "",
                        },
                      ]);
                      setNewLabel("");
                      setNewType("text");
                      setNewRequired(false);
                      setShowAddFieldForm(false);
                    }
                  }}
                  className="px-4 py-2 bg-chair-primary text-white rounded hover:bg-chair-primary-dark transition"
                >
                  Add Field
                </button>
                <button
                  onClick={() => setShowAddFieldForm(false)}
                  className="px-4 py-2 border border-red-500 text-red-500 hover:bg-red-500 hover:text-white rounded transition"
                >
                  Cancel
                </button>
              </div>
            </div>
          ) : (
            <button
              onClick={() => setShowAddFieldForm(true)}
              className="mb-6 px-4 py-2 bg-chair-primary text-white rounded hover:bg-chair-primary-dark transition"
            >
              Add New Field
            </button>
          ))}

        {/* Contact Info inputs */}
        <div className="mb-4">
          <label className="block mb-1 font-medium">Contact Email:</label>
          {editMode ? (
            <input
              type="email"
              className="w-full border p-2 rounded"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          ) : (
            <p>{email || "N/A"}</p>
          )}
        </div>

        <div className="mb-4">
          <label className="block mb-1 font-medium">Contact Phone:</label>
          {editMode ? (
            <input
              type="text"
              className="w-full border p-2 rounded"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
            />
          ) : (
            <p>{phone || "N/A"}</p>
          )}
        </div>

        <div className="mb-4">
          <label className="block mb-1 font-medium">Contact Address:</label>
          {editMode ? (
            <textarea
              className="w-full border p-2 rounded"
              value={address}
              onChange={(e) => setAddress(e.target.value)}
            />
          ) : (
            <p>{address || "N/A"}</p>
          )}
        </div>

        {/* Save Button */}
        {editMode && (
          <button
            onClick={handleSave}
            disabled={loading}
            className={`mt-4 px-6 py-2 rounded text-white ${
              loading ? "bg-gray-400 cursor-not-allowed" : "bg-chair-primary hover:bg-chair-primary-dark"
            } transition`}
          >
            {loading ? "Saving..." : "Save"}
          </button>
        )}

        {/* Message Display */}
        {message && (
          <p
            className={`mt-4 font-semibold ${
              message.type === "success" ? "text-green-600" : "text-red-600"
            }`}
          >
            {message.text}
          </p>
        )}
      </CardContent>
    </Card>
  );
};

export default ContactManager;
