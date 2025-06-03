import { useEffect, useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import useContactStore from "@/store/contactStore";

const PERMANENT_FIELDS = [
  { label: "First Name", type: "text", required: true },
  { label: "Last Name", type: "text", required: true },
  { label: "Email", type: "email", required: true },
  { label: "Phone", type: "number", required: true },
  { label: "Subject", type: "text", required: true },
  { label: "Message", type: "textarea", required: true },
];

const ContactManager = () => {
  const {
    title,
    subtitle,
    email,
    phone,
    address,
    customFields,
    setTitle,
    setSubtitle,
    setEmail,
    setPhone,
    setAddress,
    setCustomFields,
    addCustomField,
    removeCustomField,
    updateCustomField,
    resetForm
  } = useContactStore();

  const [showAddFieldForm, setShowAddFieldForm] = useState(false);
  const [newLabel, setNewLabel] = useState("");
  const [newType, setNewType] = useState("text");
  const [newRequired, setNewRequired] = useState(false);
  const [editMode, setEditMode] = useState(false);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState(null);

  useEffect(() => {
    if (message) {
      const timer = setTimeout(() => {
        setMessage(null);
      }, 5000);
      return () => clearTimeout(timer);
    }
  }, [message]);

  // Fetch initial data
  useEffect(() => {
    const fetchContactData = async () => {
      const token = localStorage.getItem("token");
      const url = `${import.meta.env.VITE_API_BASE_URL}/contact-us`;

      try {
        const response = await fetch(url, {
          method: 'GET',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`,
          },
        });

        if (response.ok) {
          const res_data = await response.json();
          const data = res_data[0]
          // Set basic contact information
          setTitle(data.title || "");
          setSubtitle(data.subtitle || "");
          setEmail(data.email || "");
          setPhone(data.phone || "");
          setAddress(data.address || "");
          
          // Handle form fields
          if (data.formFields && Array.isArray(data.formFields)) {
            // Filter out permanent fields and set custom fields
            const customFieldsData = data.formFields
              .filter((field: any) => 
                !PERMANENT_FIELDS.some(pf => 
                  pf.label.toLowerCase() === field.label.toLowerCase()
                )
              )
              .map((field: any) => ({
                id: Date.now() + Math.random(),
                label: field.label,
                type: field.inputType || 'text',
                required: field.required || false,
                value: ""
              }));
              
            setCustomFields(customFieldsData);
          }
        } else {
          console.error('Failed to fetch contact data:', response.status);
          setMessage({ type: "error", text: "Failed to load contact data" });
        }
      } catch (error) {
        console.error("Error fetching contact data:", error);
        setMessage({ type: "error", text: "Failed to load contact data" });
      }
    };

    fetchContactData();
  }, []);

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
      ...customFields.map((field, i) => ({
        label: field.label,
        fieldName: field.label.toLowerCase().replace(/\s+/g, ""),
        inputType: field.type,
        required: field.required,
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

    const url = `${import.meta.env.VITE_API_BASE_URL}/contact-us`;

    try {
      // Try POST first
      let response = await fetch(url, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify(data),
      });

      // If POST returns 404, try PUT
      if (response.status === 404) {
        response = await fetch(url, {
          method: "PUT",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify(data),
        });
      }

      if (response.ok) {
        setMessage({ type: "success", text: "Updated successfully!" });
        setEditMode(false);
      } else {
        const errorData = await response.json().catch(() => null);
        setMessage({
          type: "error",
          text: errorData?.message || `Update failed. Status: ${response.status}`,
        });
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
        {customFields.map((field) => (
          <div key={field.id} className="mb-4">
            <label className="block mb-1 font-medium">
              {field.label} {field.required && <span className="text-red-500">*</span>}
            </label>
            {editMode ? (
              field.type === "textarea" ? (
                <textarea
                  required={field.required}
                  value={field.value}
                  onChange={(e) =>
                    updateCustomField(field.id, { value: e.target.value })
                  }
                  className="w-full border p-2 rounded"
                />
              ) : (
                <input
                  type={field.type}
                  required={field.required}
                  value={field.value}
                  onChange={(e) =>
                    updateCustomField(field.id, { value: e.target.value })
                  }
                  className="w-full border p-2 rounded"
                />
              )
            ) : (
              <p className="text-gray-600">Type: {field.type}</p>
            )}

            {editMode && (
              <button
                onClick={() => removeCustomField(field.id)}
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
                      addCustomField({
                        id: Date.now(),
                        label: newLabel,
                        type: newType,
                        required: newRequired,
                        value: "",
                      });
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
        <h3 className="text-lg font-semibold mb-3 border-b pb-1 mt-6">Admin Contact Information</h3>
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
