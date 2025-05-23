import React, { useEffect, useState } from "react";
import Header from "./Header"; // Adjust as needed
import Footer from "./Footer"; // Adjust as needed

interface ContactField {
  id: number;
  label: string;
  type: string;
  required: boolean;
  value?: string;
}

const Contact = () => {
  const [pageTitle, setPageTitle] = useState("");
  const [subtitle, setSubtitle] = useState("");
  const [contactInfo, setContactInfo] = useState({
    email: "",
    phone: "",
    address: "",
    mapLink: "",
  });
  const [dynamicFields, setDynamicFields] = useState<ContactField[]>([]);

  useEffect(() => {
    const data = localStorage.getItem("adminContactData");
    if (data) {
      try {
        const parsed = JSON.parse(data);
        setPageTitle(parsed.contactEmail || "");
        setSubtitle(parsed.contactPhone || "");
        setContactInfo({
          email: parsed.contactInfoEmail || "",
          phone: parsed.contactInfoPhone || "",
          address: parsed.contactInfoAddress || "",
          mapLink: parsed.contactInfoMapLink || "",
        });
        setDynamicFields(parsed.fields || []);
      } catch (error) {
        console.error("Failed to parse contact data:", error);
      }
    }
  }, []);

  return (
    <div className="flex flex-col min-h-screen mt-[80px] bg-white text-gray-800">
      <Header />

      <main className="flex-grow px-6 md:px-20 py-16">
        <div className="max-w-3xl mx-auto space-y-12">
          {/* Page Title */}
          {pageTitle ? (
            <h1 className="text-4xl font-bold text-center text-teal-800">{pageTitle}</h1>
          ) : (
            <h1 className="text-4xl font-bold text-center text-teal-800">Contact Us</h1>
          )}

          {/* Subtitle */}
          {subtitle ? (
            <p className="text-lg text-center text-gray-600">{subtitle}</p>
          ) : (
            <p className="text-lg text-center text-gray-600">
              We'd love to hear from you! Whether you have questions, feedback, or need support—feel free to reach out.
            </p>
          )}

          {/* Dynamic Contact Form */}
          {dynamicFields.length > 0 && (
            <form className="space-y-6">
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
                    />
                  ) : (
                    <input
                      type={field.type}
                      required={field.required}
                      className="border border-gray-300 rounded-md p-3 focus:outline-none focus:ring-2 focus:ring-teal-600"
                      placeholder={field.label}
                    />
                  )}
                </div>
              ))}

              <button
                type="submit"
                className="bg-teal-700 text-white px-6 py-3 rounded-md hover:bg-teal-800 transition"
              >
                Send Message
              </button>
            </form>
          )}

          {/* Contact Information Section BELOW the form */}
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
