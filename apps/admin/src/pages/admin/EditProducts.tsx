// import React, { useState } from "react";
// import { Input } from "@/components/ui/input";
// import { Button } from "@/components/ui/button";
// import { Textarea } from "@/components/ui/textarea";
// import { Card, CardContent } from "@/components/ui/card";
// import { Switch } from "@/components/ui/switch";
// import { Label } from "@/components/ui/label";
// import { toast } from "sonner";
// import { Plus, Trash2 } from "lucide-react";

// const predefinedSpecsPayload = {
//   weightCapacity: "130 kg",
//   color: "Red",
//   frameMaterial: "Steel",
//   upholsteryMaterial: "Leather",
//   armType: "Fixed",
//   seatDimensions: "20x20",
//   seatHeight: "21 inches",
//   backDimensions: "20x22",
//   foldedDimensions: "38x14x30",
//   rearWheelSize: "26 inches",
//   frontWheelSize: "9 inches",
//   lockType: "Automatic",
//   footrestAdjustable: false,
//   seatBeltIncluded: false,
//   storagePouchSize: "Large",
//   warranty: "3 years",
//   countryOfOrigin: "Germany",
// };

// const AddProduct = () => {
//   const initialSpecs = Object.entries(predefinedSpecsPayload).map(([key, value]) => ({
//     key,
//     value: value.toString(),
//     fixed: true,
//   }));

//   const [previews, setPreviews] = useState([null]);

//   const [formData, setFormData] = useState({
//     name: "",
//     brand: "",
//     category: "",
//     sku: "",
//     tags: "",
//     images: [null],
//     price: "",
//     discountPercentage: "",
//     stockQuantity: "",
//     //availableQuantity: "",
//     description: "", 
//     specifications: initialSpecs,
//     inStock: true,
//   });

//   const handleInputChange = (e) => {
//     const { name, value } = e.target;
//     setFormData((prev) => ({ ...prev, [name]: value }));
//   };

//   const handleArrayChange = (type, index, field, value) => {
//     const updated = [...formData[type]];
//     updated[index][field] = value;
//     setFormData((prev) => ({ ...prev, [type]: updated }));
//   };

//   const addField = (type) => {
//     if (type === "specifications") {
//       setFormData((prev) => ({
//         ...prev,
//         [type]: [...prev[type], { key: "", value: "", fixed: false }],
//       }));
//     } else if (type === "images") {
//         setFormData((prev) => ({
//           ...prev,
//           images: [...prev.images, null],
//         }));
//         setPreviews((prev) => [...prev, null]);
//       }
//   };

//   const removeField = (type, index) => {
//   const updated = [...formData[type]];
//     if (type === "specifications" && updated[index].fixed) return;
//     updated.splice(index, 1);
//     setFormData((prev) => ({ ...prev, [type]: updated }));

//     if (type === "images") {
//       const updatedPreviews = [...previews];
//       updatedPreviews.splice(index, 1);
//       setPreviews(updatedPreviews);
//     }
//   };


//   const handleImageUrlChange = (index, value) => {
//     const updated = [...formData.images];
//     updated[index] = value;
//     setFormData((prev) => ({ ...prev, images: updated }));
//   };

//   const handleSubmit = async (e) => {
//   e.preventDefault();
//   toast("Submitting product...");

//   const token = localStorage.getItem("token");
//   if (!token) {
//     toast.error("Authentication token not found.");
//     return;
//   }

//   try {
//     const specificationsObj = Object.fromEntries(
//       formData.specifications
//         .filter(({ key }) => key.trim() !== "")
//         .map(({ key, value }) => [key, value])
//     );

//     const specResponse = await fetch("http://localhost:8080/products/specifications", {
//       method: "POST",
//       headers: {
//         "Content-Type": "application/json",
//         Authorization: `Bearer ${token}`,
//       },
//       body: JSON.stringify(specificationsObj),
//     });

//     if (!specResponse.ok) {
//       throw new Error("Failed to create specifications");
//     }

//     const specText = await specResponse.text();
//     const specificationId = parseInt(specText);

//     if (!specificationId || isNaN(specificationId)) {
//       throw new Error("Invalid specification ID received");
//     }

//     const tagsArray = formData.tags
//       .split(",")
//       .map((tag) => tag.trim())
//       .filter((tag) => tag !== "");

//     const form = new FormData();
//     form.append("name", formData.name);
//     form.append("description", formData.description);
//     form.append("brand", formData.brand);
//     form.append("category", formData.category);
//     form.append("sku", formData.sku);
//     form.append("price", formData.price);
//     form.append("discountPercentage", formData.discountPercentage);
//     form.append("stockQuantity", formData.stockQuantity);
//     //form.append("availableQuantity", formData.availableQuantity);
//     form.append("specificationId", specificationId.toString());
//     form.append("isActive", formData.inStock ? "true" : "false");


//     tagsArray.forEach((tag) => form.append("tags", tag));

//     formData.images.forEach((img) => {
//       if (img instanceof File) {
//         form.append("files[]", img);
//       }
//     });

//     const productResponse = await fetch("http://localhost:8080/products", {
//       method: "POST",
//       headers: {
//         Authorization: `Bearer ${token}`,
//       },
//       body: form,
//     });

//     if (!productResponse.ok) {
//       throw new Error("Failed to create product");
//     }

//     toast.success("Product and specifications added successfully!");
//   } catch (error) {
//     console.error(error);
//     toast.error(`Submission failed: ${error.message}`);
//   }
// };

//   return (
//     <form
//       onSubmit={handleSubmit}
//       className="max-w-5xl mx-auto p-6 grid grid-cols-1 md:grid-cols-2 gap-6"
//     >
//       {/* Image URLs */}
//       {/* Image Uploads */}
//       <div className="w-full flex flex-col border p-4 rounded-2xl shadow-sm">
//         <Label className="mb-2">Product Images (Upload)</Label>
//         {formData.images.map((img, idx) => (
//           <div key={idx} className="flex flex-wrap gap-2 mb-2 items-center">
//             <input
//               type="file"
//               accept="image/*"
//               className="flex-grow max-w-[calc(100%-40px)]"
//               onChange={(e) => {
//                 const file = e.target.files?.[0];
//                 if (!file) return;
//                 const updatedImages = [...formData.images];
//                 updatedImages[idx] = file;
//                 setFormData((prev) => ({ ...prev, images: updatedImages }));

//                 const updatedPreviews = [...previews];
//                 updatedPreviews[idx] = URL.createObjectURL(file);
//                 setPreviews(updatedPreviews);

//                 // When you replace an image preview, revoke old URL if any:
//                 const oldUrl = previews[idx];
//                 if (oldUrl) {
//                   URL.revokeObjectURL(oldUrl);
//                 }
//               }}
//               required={idx === 0}
//             />
//             {formData.images.length > 1 && (
//               <Button
//                 size="icon"
//                 variant="ghost"
//                 type="button"
//                 onClick={() => removeField("images", idx)}
//               >
//                 <Trash2 className="w-4 h-4 text-red-500" />
//               </Button>
//             )}
//             {/* Preview Image here */}
//             {previews[idx] && (
//               <img
//                 src={previews[idx]}
//                 alt={`preview-${idx}`}
//                 className="mt-2 max-w-[150px] max-h-[150px] object-contain rounded"
//               />
//             )}
//           </div>
//         ))}

//         <Button variant="outline" type="button" onClick={() => addField("images")}>
//           <Plus className="w-4 h-4 mr-1" /> Add Image
//         </Button>
//       </div>


//       {/* Basic Inputs */}
//       <div className="space-y-4">
//         <Input name="name" placeholder="Product Name" value={formData.name} onChange={handleInputChange} required />
//         <Input name="brand" placeholder="Brand" value={formData.brand} onChange={handleInputChange} required />
//         <Input name="category" placeholder="Category" value={formData.category} onChange={handleInputChange} required />
//         <Input name="sku" placeholder="SKU" value={formData.sku} onChange={handleInputChange} required />
//         <Input name="tags" placeholder="Tags (comma separated)" value={formData.tags} onChange={handleInputChange} />
//         <Input name="price" placeholder="Original Price" type="number" value={formData.price} onChange={handleInputChange} required />
//         <Input name="discountPercentage" placeholder="Discount Percentage" type="number" value={formData.discountPercentage} onChange={handleInputChange} />
//         <Input name="stockQuantity" placeholder="Stock Quantity" type="number" value={formData.stockQuantity} onChange={handleInputChange} required />
//         {/*<Input name="availableQuantity" placeholder="Available Quantity" type="number" value={formData.availableQuantity} onChange={handleInputChange} required />*/}
//         <Textarea name="description" placeholder="Description" value={formData.description} onChange={handleInputChange} required />
//         {/*<Textarea placeholder="Usage" value={formData.description.Usage} onChange={(e) => handleDescriptionChange("Usage", e.target.value)} />*/}
//         <div className="flex items-center justify-between">
//           <Label>In Stock</Label>
//           <Switch checked={formData.inStock} onCheckedChange={(v) => setFormData({ ...formData, inStock: v })} />
//         </div>
//       </div>

//       {/* Specifications */}
//       <div className="md:col-span-2">
//         <Card>
//           <CardContent className="space-y-2 py-4">
//             <h3 className="font-semibold text-lg">Specifications</h3>
//             {formData.specifications.map((item, idx) => (
//               <div key={idx} className="flex gap-2 mb-2 items-center">
//                 <Input
//                   value={item.key}
//                   disabled={item.fixed}
//                   className={`w-1/3 ${item.fixed ? "bg-gray-100 cursor-not-allowed" : ""}`}
//                   onChange={(e) => {
//                     if (!item.fixed) handleArrayChange("specifications", idx, "key", e.target.value);
//                   }}
//                   placeholder="Key"
//                   required={!item.fixed}
//                 />
//                 <Input
//                   placeholder={`Enter value for ${item.key || "key"}`}
//                   value={item.value}
//                   onChange={(e) => handleArrayChange("specifications", idx, "value", e.target.value)}
//                   required
//                   className="flex-grow"
//                 />
//                 {!item.fixed && (
//                   <Button size="icon" variant="ghost" type="button" onClick={() => removeField("specifications", idx)}>
//                     <Trash2 className="w-4 h-4 text-red-500" />
//                   </Button>
//                 )}
//               </div>
//             ))}
//             <Button variant="outline" type="button" onClick={() => addField("specifications")}>
//               <Plus className="w-4 h-4 mr-1" /> Add Specification
//             </Button>
//           </CardContent>
//         </Card>
//       </div>

//       <Button type="submit" className="md:col-span-2 mt-4">
//         Submit Product
//       </Button>
//     </form>
//   );
// };

// export default AddProduct;



import React, { useState } from "react";
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { Card, CardContent } from "@/components/ui/card";
import { Switch } from "@/components/ui/switch";
import { Label } from "@/components/ui/label";
import { toast } from "sonner";
import { Plus, Trash2 } from "lucide-react";

const predefinedSpecsPayload = {
  weightCapacity: "130 kg",
  color: "Red",
  frameMaterial: "Steel",
  upholsteryMaterial: "Leather",
  armType: "Fixed",
  seatDimensions: "20x20",
  seatHeight: "21 inches",
  backDimensions: "20x22",
  foldedDimensions: "38x14x30",
  rearWheelSize: "26 inches",
  frontWheelSize: "9 inches",
  lockType: "Automatic",
  footrestAdjustable: false,
  seatBeltIncluded: false,
  storagePouchSize: "Large",
  warranty: "3 years",
  countryOfOrigin: "Germany",
};

const AddProduct = () => {
  const initialSpecs = Object.entries(predefinedSpecsPayload).map(([key, value]) => ({
    key,
    value: value.toString(),
    fixed: true,
  }));

  const [previews, setPreviews] = useState([null]);

  const [formData, setFormData] = useState({
    name: "",
    brand: "",
    category: "",
    sku: "",
    tags: "",
    images: [null],
    price: "",
    discountPercentage: "",
    stockQuantity: "",
    description: "",
    specifications: initialSpecs,
    inStock: true,
  });

  const handleInputChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const handleArrayChange = (type, index, field, value) => {
    const updated = [...formData[type]];
    updated[index][field] = value;
    setFormData((prev) => ({ ...prev, [type]: updated }));
  };

  const addField = (type) => {
    if (type === "specifications") {
      setFormData((prev) => ({
        ...prev,
        [type]: [...prev[type], { key: "", value: "", fixed: false }],
      }));
    } else if (type === "images") {
      setFormData((prev) => ({
        ...prev,
        images: [...prev.images, null],
      }));
      setPreviews((prev) => [...prev, null]);
    }
  };

  const removeField = (type, index) => {
    const updated = [...formData[type]];
    if (type === "specifications" && updated[index].fixed) return;
    updated.splice(index, 1);
    setFormData((prev) => ({ ...prev, [type]: updated }));

    if (type === "images") {
      const updatedPreviews = [...previews];
      updatedPreviews.splice(index, 1);
      setPreviews(updatedPreviews);
    }
  };

  const finalPrice = formData.price && formData.discountPercentage
    ? (
        parseFloat(formData.price) -
        (parseFloat(formData.price) * parseFloat(formData.discountPercentage)) / 100
      ).toFixed(2)
    : "";

  const handleSubmit = async (e) => {
    e.preventDefault();
    toast("Submitting product...");

    const token = localStorage.getItem("token");
    if (!token) {
      toast.error("Authentication token not found.");
      return;
    }

    try {
      // Step 1: Submit specifications
      const specificationsObj = Object.fromEntries(
        formData.specifications
          .filter(({ key }) => key.trim() !== "")
          .map(({ key, value }) => [key, value])
      );

      const specResponse = await fetch("http://localhost:8080/products/specifications", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify(specificationsObj),
      });

      if (!specResponse.ok) throw new Error("Failed to create specifications");

      const specIdText = await specResponse.text();
      const specificationId = parseInt(specIdText);

      if (!specificationId || isNaN(specificationId)) {
        throw new Error("Invalid specification ID");
      }

      // Step 2: Submit product with files as multipart/form-data
      const tagsArray = formData.tags
        .split(",")
        .map((tag) => tag.trim())
        .filter((tag) => tag !== "");

      const productDto = {
        name: formData.name,
        description: formData.description,
        brand: formData.brand,
        category: formData.category,
        sku: formData.sku,
        price: formData.price,
        discountPercentage: formData.discountPercentage,
        stockQuantity: formData.stockQuantity,
        isActive: formData.inStock,
        specificationId,
        tags: tagsArray,
        images: [],
      };

      const form = new FormData();
      form.append("productDto", new Blob([JSON.stringify(productDto)], { type: "application/json" }));

      formData.images.forEach((img) => {
        if (img instanceof File) {
          form.append("files", img);
        }
      });

      const productResponse = await fetch("http://localhost:8080/products", {
        method: "POST",
        headers: {
          Authorization: `Bearer ${token}`,
        },
        body: form,
      });

      if (!productResponse.ok) throw new Error("Failed to create product");

      toast.success("Product and specifications added successfully!");
    } catch (error) {
      console.error(error);
      toast.error(`Submission failed: ${error.message}`);
    }
  };

  return (
    <form
      onSubmit={handleSubmit}
      className="max-w-4xl shadow-md p-4 relative mx-auto grid grid-cols-1 md:grid-cols-2 gap-6 rounded-2xl"
    >
      {/* Image Upload */}
      <div className="w-full flex flex-col border p-4 shadow-sm">
        <Label className="mb-2">Product Images (Upload)</Label>
        {formData.images.map((img, idx) => (
          <div key={idx} className="flex flex-wrap gap-2 mb-2 items-center">
            <input
              type="file"
              accept="image/*"
              className="flex-grow max-w-[calc(100%-40px)]"
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (!file) return;
                const updatedImages = [...formData.images];
                updatedImages[idx] = file;
                setFormData((prev) => ({ ...prev, images: updatedImages }));

                const updatedPreviews = [...previews];
                updatedPreviews[idx] = URL.createObjectURL(file);
                setPreviews(updatedPreviews);

                const oldUrl = previews[idx];
                if (oldUrl) {
                  URL.revokeObjectURL(oldUrl);
                }
              }}
              required={idx === 0}
            />
            {formData.images.length > 1 && (
              <Button
                size="icon"
                variant="ghost"
                type="button"
                onClick={() => removeField("images", idx)}
              >
                <Trash2 className="w-4 h-4 text-red-500" />
              </Button>
            )}
            {previews[idx] && (
              <img
                src={previews[idx]}
                alt={`preview-${idx}`}
                className="mt-2 max-w-[150px] max-h-[150px] object-contain rounded"
              />
            )}
          </div>
        ))}

        <Button variant="outline" type="button" onClick={() => addField("images")}>
          <Plus className="w-4 h-4 mr-1" /> Add Image
        </Button>
      </div>

      {/* Inputs */}
      <div className="space-y-4">
        <Input name="name" placeholder="Product Name" value={formData.name} onChange={handleInputChange} required />
        <Input name="brand" placeholder="Brand" value={formData.brand} onChange={handleInputChange} required />
        <Input name="category" placeholder="Category" value={formData.category} onChange={handleInputChange} required />
        <Input name="sku" placeholder="SKU" value={formData.sku} onChange={handleInputChange} required />
        <Input name="tags" placeholder="Tags (comma separated)" value={formData.tags} onChange={handleInputChange} />
        <Input name="price" placeholder="Original Price" type="number" value={formData.price} onChange={handleInputChange} required />
        <Input name="discountPercentage" placeholder="Discount %" type="number" value={formData.discountPercentage} onChange={handleInputChange} />
        {finalPrice && (
          <div className="text-sm text-chair-secondary font-semibold">
            Final Price after Discount: ₹{finalPrice}
          </div>
        )}
        <Input name="stockQuantity" placeholder="Stock Quantity" type="number" value={formData.stockQuantity} onChange={handleInputChange} required />
        <Textarea name="description" placeholder="Description" value={formData.description} onChange={handleInputChange} required />
        <div className="flex items-center justify-between">
          <Label>In Stock</Label>
          <Switch checked={formData.inStock} onCheckedChange={(v) => setFormData({ ...formData, inStock: v })} />
        </div>
      </div>

      {/* Specifications */}
      <div className="md:col-span-2">
        <Card>
          <CardContent className="space-y-2 py-4">
            <h3 className="font-semibold text-lg">Specifications</h3>
            {formData.specifications.map((item, idx) => (
              <div key={idx} className="flex gap-2 mb-2 items-center">
                <Input
                  value={item.key}
                  disabled={item.fixed}
                  className={`w-1/3 ${item.fixed ? "bg-gray-100 cursor-not-allowed" : ""}`}
                  onChange={(e) => {
                    if (!item.fixed) handleArrayChange("specifications", idx, "key", e.target.value);
                  }}
                  placeholder="Key"
                  required={!item.fixed}
                />
                <Input
                  placeholder={`Enter value for ${item.key || "key"}`}
                  value={item.value}
                  onChange={(e) => handleArrayChange("specifications", idx, "value", e.target.value)}
                  required
                  className="flex-grow"
                />
                {!item.fixed && (
                  <Button size="icon" variant="ghost" type="button" onClick={() => removeField("specifications", idx)}>
                    <Trash2 className="w-4 h-4 text-red-500" />
                  </Button>
                )}
              </div>
            ))}
            <Button variant="outline" type="button" onClick={() => addField("specifications")}>
              <Plus className="w-4 h-4 mr-1" /> Add Specification
            </Button>
          </CardContent>
        </Card>
      </div>

      <Button type="submit" className="md:col-span-2 mt-4">
        Submit Product
      </Button>
    </form>
  );
};

export default AddProduct;