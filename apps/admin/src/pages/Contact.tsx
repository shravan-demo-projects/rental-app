import React, { useEffect, useState } from "react";
import Header from "./Header";
import Footer from "./Footer";

interface ContactField {
  id: number;
  label: string;
  type: string;
  required: boolean;
  value?: string;
  fieldName?: string;
}

const Contact = () => {
  const [pageTitle, setPageTitle] = useState("");
  const [subtitle, setSubtitle] = useState("");
  const [contactInfo, setContactInfo] = useState({
    email: "",
    phone: "",
    address: ""
  });

  const [dynamicFields, setDynamicFields] = useState<ContactField[]>([]);
  const [formValues, setFormValues] = useState<{ [key: string]: string }>({});
  const [submitStatus, setSubmitStatus] = useState<string | null>(null);
  const [isError, setIsError] = useState<boolean>(false);
  const [isLoading, setIsLoading] = useState<boolean>(false);

  useEffect(() => {
    fetch("http://localhost:8080/user/contact-us")
      .then((res) => {
        if (!res.ok) throw new Error("Failed to fetch contact data");
        return res.json();
      })
      .then((data) => {
        const contactData = Array.isArray(data) ? data[0] : data;
        setPageTitle(contactData.title || "");
        setSubtitle(contactData.subtitle || "");
        setContactInfo({
          email: contactData.email || "",
          phone: contactData.phone || "",
          address: contactData.address || ""
        });

        const mappedFields = (contactData.formFields || []).map(
          (field: any, index: number) => ({
            id: index + 1,
            label: field.label,
            type: field.inputType,
            required: field.required,
            fieldName: field.fieldName
          })
        );

        setDynamicFields(mappedFields);

        const initialValues: { [key: string]: string } = {};
        mappedFields.forEach((f) => {
          initialValues[f.fieldName || `field${f.id}`] = "";
        });
        setFormValues(initialValues);
      })
      .catch((error) => {
        console.error("Failed to fetch contact data:", error);
      });
  }, []);

  const handleChange = (fieldName: string, value: string) => {
    setFormValues((prev) => ({ ...prev, [fieldName]: value }));
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setIsLoading(true);
    setSubmitStatus(null);

    const mappedValues: { [key: string]: string } = { ...formValues };
    if (mappedValues.firstname) {
      mappedValues.firstName = mappedValues.firstname;
      delete mappedValues.firstname;
    }
    if (mappedValues.lastname) {
      mappedValues.lastName = mappedValues.lastname;
      delete mappedValues.lastname;
    }

    fetch(`${import.meta.env.VITE_API_BASE_URL}/user/contact-us`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify(mappedValues),
    })
      .then(async (res) => {
        setIsLoading(false);
        if (!res.ok) {
          const errorText = await res.text();
          throw new Error(errorText || "Failed to submit form");
        }

        try {
          const data = await res.json();
          setSubmitStatus(data.message || "Message sent successfully!");
        } catch {
          setSubmitStatus("Message sent successfully!");
        }

        setIsError(false);

        const clearedValues: { [key: string]: string } = {};
        dynamicFields.forEach((f) => {
          clearedValues[f.fieldName || `field${f.id}`] = "";
        });
        setFormValues(clearedValues);

        setTimeout(() => setSubmitStatus(null), 3000);
      })
      .catch((error) => {
        setIsLoading(false);
        setIsError(true);
        setSubmitStatus("Error submitting form. Please try again.");
        console.error("Submission error:", error.message);
        setTimeout(() => setSubmitStatus(null), 3000);
      });
  };

  return (
    <div className="flex flex-col min-h-screen mt-[80px] bg-white text-gray-800">
      <Header />

      <main className="flex-grow px-6 md:px-20 py-16">
        <div className="max-w-3xl mx-auto space-y-12">
          <h1 className="text-4xl font-bold text-center text-teal-800">
            {pageTitle || "Contact Us"}
          </h1>

          <p className="text-lg text-center text-gray-600">
            {subtitle ||
              "We'd love to hear from you! Whether you have questions, feedback, or need support—feel free to reach out."}
          </p>

          {dynamicFields.length > 0 && (
            <form className="space-y-6" onSubmit={handleSubmit}>
              <h2 className="text-2xl font-semibold text-teal-700">Send a Message</h2>

              {dynamicFields.map((field) => (
                <div className="flex flex-col" key={field.id}>
                  <label className="text-sm text-gray-700 mb-2">
                    {field.label} {field.required && <span className="text-red-500">*</span>}
                  </label>
                  {field.type === "textarea" ? (
                    <textarea
                      required={field.required}
                      className="border border-gray-300 rounded-md p-3 focus:outline-none focus:ring-2 focus:ring-teal-600"
                      placeholder={field.label}
                      value={formValues[field.fieldName || ""]}
                      onChange={(e) => handleChange(field.fieldName || "", e.target.value)}
                    />
                  ) : (
                    <input
                      type={field.type}
                      required={field.required}
                      className="border border-gray-300 rounded-md p-3 focus:outline-none focus:ring-2 focus:ring-teal-600"
                      placeholder={field.label}
                      value={formValues[field.fieldName || ""]}
                      onChange={(e) => handleChange(field.fieldName || "", e.target.value)}
                    />
                  )}
                </div>
              ))}

              <button
                type="submit"
                className={`bg-teal-700 text-white px-6 py-3 rounded-md hover:bg-teal-800 transition flex items-center justify-center gap-2 ${
                  isLoading ? "cursor-not-allowed opacity-70" : ""
                }`}
                disabled={isLoading}
              >
                {isLoading ? (
                  <>
                    <svg
                      className="animate-spin h-5 w-5 text-white"
                      xmlns="http://www.w3.org/2000/svg"
                      fill="none"
                      viewBox="0 0 24 24"
                    >
                      <circle
                        className="opacity-25"
                        cx="12"
                        cy="12"
                        r="10"
                        stroke="currentColor"
                        strokeWidth="4"
                      ></circle>
                      <path
                        className="opacity-75"
                        fill="currentColor"
                        d="M4 12a8 8 0 018-8v8z"
                      ></path>
                    </svg>
                    Sending...
                  </>
                ) : (
                  "Send Message"
                )}
              </button>
            </form>
          )}

          {/* Submission Status */}
          {submitStatus && (
            <div
              className={`mt-6 px-4 py-3 rounded-md text-sm font-medium flex items-center justify-center gap-2 
              ${isError ? "bg-red-100 text-red-700" : "bg-green-100 text-green-700"}`}
            >
              {isError ? "❌" : "✅"} {submitStatus}
            </div>
          )}

          {/* Contact Information */}
          <div className="bg-gray-50 p-6 rounded-md shadow-md space-y-3">
            <h2 className="text-2xl font-semibold text-teal-700">Contact Information</h2>
            {contactInfo.email && (
              <p>
                <strong>Email:</strong>{" "}
                <a href={`mailto:${contactInfo.email}`} className="text-teal-600 underline">
                  {contactInfo.email}
                </a>
              </p>
            )}
            {contactInfo.phone && <p><strong>Phone:</strong> {contactInfo.phone}</p>}
            {contactInfo.address && <p><strong>Address:</strong> {contactInfo.address}</p>}
          </div>
        </div>
      </main>

      <Footer />
    </div>
  );
};

export default Contact;
